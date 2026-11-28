/**
 * Pasa texto a bits y bits a texto.
 *
 * DUEÑA: Persona 1 (Jeremy Torosina).
 * La usan: Main (Persona 2) y Receptor (Persona 3).
 *
 * Código base: el de Jeremy (aBit, rellenar7 y aTexto), con los nombres del contrato y las
 * validaciones que pide el proyecto.
 */
public class ConversorBits {

    /**
     * Convierte el texto a un arreglo de bits: 7 bits por carácter (ASCII), el bit más
     * significativo primero.
     *
     * Ejemplo: "A" (código 65) -> {1,0,0,0,0,0,1}
     *
     * Lanza IllegalArgumentException con un mensaje claro (sin tildes) si:
     *  - el texto es null o vacío,
     *  - tiene más de Constantes.MAX_CARACTERES caracteres (los espacios cuentan),
     *  - algún carácter no es ASCII imprimible (código menor que 32 o mayor que 126).
     *    Así quedan fuera tildes, ñ, diéresis y símbolos raros.
     *
     * @return arreglo de texto.length() * 7 bits (máximo 70)
     */
    public static int[] textoABits(String texto) {
        if (texto == null || texto.isEmpty()) {
            throw new IllegalArgumentException("El mensaje esta vacio");
        }
        if (texto.length() > Constantes.MAX_CARACTERES) {
            throw new IllegalArgumentException("El mensaje tiene " + texto.length()
                    + " caracteres y el maximo es " + Constantes.MAX_CARACTERES);
        }
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c < 32 || c > 126) {
                throw new IllegalArgumentException("El caracter de la posicion " + (i + 1)
                        + " no es ASCII imprimible (sin tildes, enies ni simbolos raros)");
            }
        }

        int[] bitsTotales = new int[texto.length() * Constantes.BITS_POR_CARACTER];

        for (int i = 0; i < texto.length(); i++) {
            char letra = texto.charAt(i);
            String bits = rellenar7(Integer.toBinaryString(letra));

            for (int j = 0; j < bits.length(); j++) {
                int bit = Integer.parseInt(bits.substring(j, j + 1));
                bitsTotales[(i * Constantes.BITS_POR_CARACTER) + j] = bit;
            }
        }
        return bitsTotales;
    }

    /**
     * Operación inversa: lee los bits de 7 en 7 y devuelve el texto.
     *
     * Ejemplo: {1,0,0,0,0,0,1} -> "A"
     *
     * Lanza IllegalArgumentException si la cantidad de bits no es múltiplo de 7.
     * Si un grupo de 7 bits no es un carácter imprimible (puede pasar cuando hubo errores),
     * pone '?' en su lugar en vez de lanzar excepción: el Receptor debe poder mostrar algo.
     */
    public static String bitsATexto(int[] bits) {
        if (bits.length % Constantes.BITS_POR_CARACTER != 0) {
            throw new IllegalArgumentException("La cantidad de bits (" + bits.length + ") no es multiplo de "
                    + Constantes.BITS_POR_CARACTER);
        }
        String palabra = "";
        int bitIndice = 0;
        while (bitIndice < bits.length) {
            int resultado = 0;
            for (int i = 0; i < Constantes.BITS_POR_CARACTER; i++) {
                resultado = resultado * 2 + bits[bitIndice];
                bitIndice++;
            }
            if (resultado >= 32 && resultado <= 126) {
                palabra += (char) resultado;
            } else {
                palabra += '?';
            }
        }
        return palabra;
    }

    /** Completa con ceros a la izquierda hasta tener 7 bits. Ej.: "100000" -> "0100000". */
    private static String rellenar7(String bits) {
        int bitsQueMeFaltan = Constantes.BITS_POR_CARACTER - bits.length();
        for (int i = 1; i <= bitsQueMeFaltan; i++) {
            bits = '0' + bits;
        }
        return bits;
    }

    private ConversorBits() { }
}
