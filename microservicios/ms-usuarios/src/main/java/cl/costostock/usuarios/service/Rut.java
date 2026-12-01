package cl.costostock.usuarios.service;

/** Valida un RUT chileno con su dígito verificador (módulo 11), igual que la app. */
final class Rut {

    private Rut() {
    }

    static boolean esValido(String rut) {
        if (rut == null) return false;
        String limpio = rut.replace(".", "").replace("-", "").trim().toUpperCase();
        if (!limpio.matches("\\d{7,8}[\\dK]")) return false;
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        return digitoVerificador(cuerpo) == limpio.charAt(limpio.length() - 1);
    }

    private static char digitoVerificador(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resto = 11 - suma % 11;
        if (resto == 11) return '0';
        return resto == 10 ? 'K' : (char) ('0' + resto);
    }
}
