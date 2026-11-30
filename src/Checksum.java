import java.util.Arrays;

/**
 * Checksum de internet (suma de bloques de 16 bits con acarreo circular).
 *
 * DUENA: Persona 2.
 * La usan: Trama (Persona 2) y Receptor (Persona 3).
 *
 * PASOS DEL ALGORITMO:
 *  1. Partir los datos en bloques de 16 bits. Si el ultimo queda corto, se completa con ceros
 *     a la DERECHA (70 bits no son multiplo de 16).
 *  2. Sumar todos los bloques. Si la suma se pasa de 16 bits, el acarreo se suma de nuevo
 *     al resultado (acarreo circular).
 *  3. Invertir todos los bits de la suma (complemento a uno). Ese es el checksum.
 *
 * Ejemplo para probar: datos = 0000000000000001 y 0000000000000010 (dos bloques)
 *   suma = 3 -> checksum = 1111111111111100
 */
public class Checksum {

    /**
     * Calcula el checksum. Imprime los pasos (bloques, suma parcial, resultado).
     *
     * @param datos bits del mensaje (entre 7 y 70 bits)
     * @return arreglo de Constantes.BITS_CHECKSUM (16) bits
     */
    public static int[] calcular(int[] datos) {
        validar(datos);
        int n = Constantes.BITS_CHECKSUM;
        int mascara = (1 << n) - 1;
        int bloques = (datos.length + n - 1) / n;

        System.out.println("  Checksum: " + datos.length + " bits de datos en " + bloques
                + " bloques de " + n + " bits (el ultimo se completa con ceros a la derecha)");

        int suma = 0;
        for (int b = 0; b < bloques; b++) {
            int[] bloque = new int[n];                 // ya viene en ceros
            for (int i = 0; i < n; i++) {
                int pos = b * n + i;
                if (pos < datos.length) {
                    bloque[i] = datos[pos];
                }
            }
            suma += Bits.aEntero(bloque);
            // Si hay acarreo, se suma de nuevo al resultado
            while ((suma >> n) != 0) {
                suma = (suma & mascara) + (suma >> n);
            }
            System.out.println("    bloque " + (b + 1) + " = " + Bits.aTexto(bloque)
                    + "  suma parcial = " + Bits.aTexto(Bits.deEntero(suma, n)));
        }

        int complemento = (~suma) & mascara;
        int[] checksum = Bits.deEntero(complemento, n);
        System.out.println("  Checksum: suma = " + Bits.aTexto(Bits.deEntero(suma, n))
                + ", complemento a uno = " + Bits.aTexto(checksum));
        return checksum;
    }

    /**
     * Revisa si el checksum recibido corresponde a los datos recibidos.
     * Imprime los pasos de la verificacion.
     *
     * @param datos    bits del mensaje tal como llegaron
     * @param checksum los 16 bits de checksum tal como llegaron
     * @return true si no se detecta error; false si se detecta error
     */
    public static boolean verificar(int[] datos, int[] checksum) {
        validar(datos);
        if (checksum == null || checksum.length != Constantes.BITS_CHECKSUM) {
            throw new IllegalArgumentException("El checksum debe tener " + Constantes.BITS_CHECKSUM + " bits");
        }
        System.out.println("  Checksum: recalculando sobre los datos recibidos");
        int[] esperado = calcular(datos);
        boolean ok = Arrays.equals(esperado, checksum);
        System.out.println("  Checksum recibido    = " + Bits.aTexto(checksum));
        System.out.println("  Checksum recalculado = " + Bits.aTexto(esperado));
        System.out.println(ok ? "  Checksum: sin error" : "  Checksum: ERROR DETECTADO");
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

    private Checksum() { }
}
