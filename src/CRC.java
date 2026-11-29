import java.util.Arrays;

/**
 * CRC (division de bits con XOR; el residuo viaja junto al mensaje).
 *
 * DUENA: Persona 2.
 * La usan: Trama (Persona 2) y Receptor (Persona 3).
 *
 * El polinomio esta en Constantes.GENERADOR_CRC (por ahora PROVISIONAL: CRC-16).
 * Confirmenlo con el ejercicio de las diapositivas del profesor.
 *
 * PASOS DEL ALGORITMO:
 *  1. Al mensaje se le agregan BITS_CRC ceros al final.
 *  2. Se divide entre el generador usando XOR en vez de restas.
 *  3. El residuo (BITS_CRC bits) es el CRC.
 *  4. El receptor verifica recalculando el CRC de los datos y comparandolo con el recibido.
 *
 * Ejemplo para probar (solo vale con el polinomio provisional): los 9 caracteres "123456789"
 * escritos con 8 bits cada uno (OJO: 8, no 7, solo para esta prueba) dan el CRC 0x31C3 =
 * 0011000111000011.
 */
public class CRC {

    /**
     * Calcula el CRC. Imprime los pasos de la division.
     *
     * @param datos bits del mensaje (entre 7 y 70 bits)
     * @return arreglo de Constantes.BITS_CRC bits
     */
    public static int[] calcular(int[] datos) {
        validar(datos);
        int[] g = Constantes.GENERADOR_CRC;
        int r = Constantes.BITS_CRC;

        System.out.println("  CRC: generador = " + Bits.aTexto(g) + " (" + g.length + " bits)");
        System.out.println("  CRC: se agregan " + r + " ceros al final de los " + datos.length + " bits de datos");

        // Mensaje seguido de r ceros
        int[] resto = Bits.concatenar(datos, new int[r]);

        // Division larga: cada vez que el bit actual es 1, se hace XOR con el generador
        int pasos = 0;
        for (int i = 0; i < datos.length; i++) {
            if (resto[i] == 1) {
                for (int j = 0; j < g.length; j++) {
                    resto[i + j] ^= g[j];
                }
                pasos++;
            }
        }
        System.out.println("  CRC: la division uso " + pasos + " XOR con el generador");

        int[] crc = Bits.subarreglo(resto, datos.length, datos.length + r);
        System.out.println("  CRC: residuo = " + Bits.aTexto(crc));
        return crc;
    }

    /**
     * Revisa si el CRC recibido corresponde a los datos recibidos. Imprime los pasos.
     * Recuerda: el CRC solo DETECTA errores, no los corrige.
     *
     * @param datos bits del mensaje tal como llegaron
     * @param crc   los bits de CRC tal como llegaron
     * @return true si no se detecta error; false si se detecta error
     */
    public static boolean verificar(int[] datos, int[] crc) {
        validar(datos);
        if (crc == null || crc.length != Constantes.BITS_CRC) {
            throw new IllegalArgumentException("El CRC debe tener " + Constantes.BITS_CRC + " bits");
        }
        System.out.println("  CRC: recalculando sobre los datos recibidos");
        int[] esperado = calcular(datos);
        boolean ok = Arrays.equals(esperado, crc);
        System.out.println("  CRC recibido    = " + Bits.aTexto(crc));
        System.out.println("  CRC recalculado = " + Bits.aTexto(esperado));
        System.out.println(ok ? "  CRC: sin error" : "  CRC: ERROR DETECTADO");
        return ok;
    }

    private static void validar(int[] datos) {
        if (datos == null || datos.length == 0) {
            throw new IllegalArgumentException("Los datos no pueden estar vacios");
        }
        for (int b : datos) {
            if (b != 0 && b != 1) {
                throw new IllegalArgumentException("Los datos solo pueden tener 0 y 1");
            }
        }
    }

    private CRC() { }
}
