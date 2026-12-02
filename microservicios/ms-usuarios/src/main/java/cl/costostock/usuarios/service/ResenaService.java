package cl.costostock.usuarios.service;

import cl.costostock.usuarios.client.VoucherRemoto;
import cl.costostock.usuarios.client.VouchersClient;
import cl.costostock.usuarios.dto.ResenaRequest;
import cl.costostock.usuarios.dto.ResenaResponse;
import cl.costostock.usuarios.exception.ReglaNegocioException;
import cl.costostock.usuarios.exception.SinPermisoException;
import cl.costostock.usuarios.model.Resena;
import cl.costostock.usuarios.repository.ResenaRepository;
import cl.costostock.usuarios.seguridad.UsuarioActual;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Calificaciones de las tiendas. Solo puede calificar quien compró en ellas. */
@Service
public class ResenaService {

    private final ResenaRepository repository;
    private final VouchersClient vouchersClient;

    public ResenaService(ResenaRepository repository, VouchersClient vouchersClient) {
        this.repository = repository;
        this.vouchersClient = vouchersClient;
    }

    public List<ResenaResponse> listar(UsuarioActual usuario) {
        return repository.findAll().stream()
                .map(r -> ResenaResponse.desde(r, usuario.id()))
                .toList();
    }

    /**
     * Le pregunta a ms-vouchers si la compra existe, si es de esta persona y si incluye la tienda.
     * Debe estar retirada: si no, se podría comprar, calificar y anular para inflar las estrellas.
     * Si ya la había calificado, cambia las estrellas en vez de crear otra reseña.
     */
    @Transactional
    public ResenaResponse calificar(ResenaRequest request, UsuarioActual usuario, String token) {
        VoucherRemoto voucher = vouchersClient.obtener(request.codigoVoucher(), token);
        if (!usuario.id().equals(voucher.usuarioId()) || !voucher.incluyeTienda(request.proveedorId())) {
            throw new SinPermisoException("Solo puedes calificar tiendas donde compraste");
        }
        if (!voucher.fueRetirado()) {
            throw new ReglaNegocioException("Podrás calificar cuando confirmes el retiro");
        }
        Resena resena = repository
                .findByCodigoVoucherAndProveedorId(voucher.codigo(), request.proveedorId())
                .orElseGet(Resena::new);
        resena.setCodigoVoucher(voucher.codigo());
        resena.setProveedorId(request.proveedorId());
        resena.setUsuarioId(usuario.id());
        resena.setEstrellas(request.estrellas());
        resena.setFecha(System.currentTimeMillis());
        return ResenaResponse.desde(repository.save(resena), usuario.id());
    }
}
