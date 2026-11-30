import java.util.Arrays;

/**
 * Arma la trama con todos sus campos y la vuelve a separar.
 *
 * DUENA: Persona 2.
 * La usan: Main (Persona 2) y Receptor (Persona 3).
 *
 * FORMATO DE LA TRAMA (en este orden, de izquierda a derecha):
 *
 *   | bandera | sentido | longitud | palabra Hamming            | checksum | crc      |
 *   | 8 bits  | 1 bit   | 4 bits   | Hamming.longitudPalabra(n) | 16 bits  | BITS_CRC |
 *
 *  - bandera: Constantes.BANDERA
 *  - sentido: Constantes.SENTIDO_ENVIO al armar
 *  - longitud: cantidad de CARACTERES del mensaje (n / 7), en 4 bits (Bits.deEntero)
 *  - palabra Hamming: Hamming.codificar(datos)
 *  - checksum: Checksum.calcular(datos)   <- sobre los datos ORIGINALES, no sobre la palabra Hamming
 *  - crc: CRC.calcular(datos)             <- sobre los datos ORIGINALES, no sobre la palabra Hamming
 *
 * Para 10 caracteres (70 bits): 13 + 78 + 16 + 16 = 123 bits.
 */
public class Trama {

    /**
     * Arma la trama completa. Imprime cada campo.
     *
     * Lanza IllegalArgumentException si datos.length no es multiplo de 7 o no esta entre
     * 7 y Constantes.MAX_BITS_DATOS.
     *
     * @param datos bits del mensaje
     * @return la trama en bits
     */
    public static int[] armar(int[] datos) {
        if (datos == null || datos.length < Constantes.BITS_POR_CARACTER
                || datos.length > Constantes.MAX_BITS_DATOS
                || datos.length % Constantes.BITS_POR_CARACTER != 0) {
            throw new IllegalArgumentException("Los datos deben tener entre " + Constantes.BITS_POR_CARACTER
                    + " y " + Constantes.MAX_BITS_DATOS + " bits y ser multiplo de "
                    + Constantes.BITS_POR_CARACTER);
        }
        for (int b : datos) {
            if (b != 0 && b != 1) {
                throw new IllegalArgumentException("Los datos solo pueden tener 0 y 1");
            }
        }

        int caracteres = datos.length / Constantes.BITS_POR_CARACTER;
        System.out.println("  Trama: armando con " + caracteres + " caracteres (" + datos.length + " bits de datos)");

        int[] bandera = Constantes.BANDERA;
        int[] sentido = Bits.deEntero(Constantes.SENTIDO_ENVIO, Constantes.BITS_SENTIDO);
        int[] longitud = Bits.deEntero(caracteres, Constantes.BITS_LONGITUD);

        System.out.println("  Trama: Hamming sobre los datos");
        int[] palabra = Hamming.codificar(datos);
        System.out.println("  Trama: Checksum sobre los datos originales");
        int[] checksum = Checksum.calcular(datos);
        System.out.println("  Trama: CRC sobre los datos originales");
        int[] crc = CRC.calcular(datos);

        System.out.println("  Trama: bandera  = " + Bits.aTexto(bandera));
        System.out.println("  Trama: sentido  = " + Bits.aTexto(sentido));
        System.out.println("  Trama: longitud = " + Bits.aTexto(longitud) + " (" + caracteres + " caracteres)");
        System.out.println("  Trama: palabra Hamming (" + palabra.length + " bits) = " + Bits.aTexto(palabra));
        System.out.println("  Trama: checksum = " + Bits.aTexto(checksum));
        System.out.println("  Trama: crc      = " + Bits.aTexto(crc));

        return Bits.concatenar(bandera, sentido, longitud, palabra, checksum, crc);
    }

    /**
     * Separa una trama recibida en sus campos. NO lanza excepcion si la trama esta danada:
     * devuelve CamposTrama.invalida("motivo") en estos casos:
     *  1. trama.length es menor que Constantes.BITS_CABECERA,
     *  2. la bandera recibida no es igual a Constantes.BANDERA,
     *  3. el bit de sentido no vale Constantes.SENTIDO_ENVIO,
     *  4. la longitud leida no esta entre 1 y Constantes.MAX_CARACTERES,
     *  5. el tamano total no coincide con el esperado:
     *     BITS_CABECERA + Hamming.longitudPalabra(longitud * 7) + BITS_CHECKSUM + BITS_CRC.
     * Si todo cuadra, corta con Bits.subarreglo y devuelve new CamposTrama(...).
     *
     * @param trama bits recibidos (ya pasados por Manchester.decodificar)
     */
    public static CamposTrama leer(int[] trama) {
        System.out.println("  Trama: separando los campos de la trama recibida");

        if (trama == null || trama.length < Constantes.BITS_CABECERA) {
            return invalida("la trama es mas corta que la cabecera ("
                    + (trama == null ? 0 : trama.length) + " bits)");
        }

        int finBandera = Constantes.BITS_BANDERA;
        int finSentido = finBandera + Constantes.BITS_SENTIDO;
        int finCabecera = Constantes.BITS_CABECERA;

        int[] bandera = Bits.subarreglo(trama, 0, finBandera);
        if (!Arrays.equals(bandera, Constantes.BANDERA)) {
            return invalida("la bandera recibida " + Bits.aTexto(bandera)
                    + " no es la esperada " + Bits.aTexto(Constantes.BANDERA));
        }

        // Decision del grupo (README, seccion 6): se exige el bit de sentido.
        // Si el grupo decide NO revisarlo, se borra solo este bloque if.
        int sentido = trama[finBandera];
        if (sentido != Constantes.SENTIDO_ENVIO) {
            return invalida("el bit de sentido vale " + sentido
                    + " y deberia valer " + Constantes.SENTIDO_ENVIO);
        }

        int caracteres = Bits.aEntero(Bits.subarreglo(trama, finSentido, finCabecera));
        if (caracteres < 1 || caracteres > Constantes.MAX_CARACTERES) {
            return invalida("la longitud leida (" + caracteres + ") no esta entre 1 y "
                    + Constantes.MAX_CARACTERES);
        }

        int largoPalabra = Hamming.longitudPalabra(caracteres * Constantes.BITS_POR_CARACTER);
        int esperado = Constantes.BITS_CABECERA + largoPalabra
                + Constantes.BITS_CHECKSUM + Constantes.BITS_CRC;
        if (trama.length != esperado) {
            return invalida("el tamano de la trama (" + trama.length + " bits) no coincide con el esperado ("
                    + esperado + " bits) para " + caracteres + " caracteres");
        }

        int finPalabra = finCabecera + largoPalabra;
        int finChecksum = finPalabra + Constantes.BITS_CHECKSUM;

        int[] cabecera = Bits.subarreglo(trama, 0, finCabecera);
        int[] palabra = Bits.subarreglo(trama, finCabecera, finPalabra);
        int[] checksum = Bits.subarreglo(trama, finPalabra, finChecksum);
        int[] crc = Bits.subarreglo(trama, finChecksum, trama.length);

        System.out.println("  Trama: cabecera = " + Bits.aTexto(cabecera) + " (" + caracteres + " caracteres)");
        System.out.println("  Trama: palabra Hamming (" + palabra.length + " bits) = " + Bits.aTexto(palabra));
        System.out.println("  Trama: checksum = " + Bits.aTexto(checksum));
        System.out.println("  Trama: crc      = " + Bits.aTexto(crc));

        return new CamposTrama(caracteres, cabecera, palabra, checksum, crc);
    }

    /** Imprime el motivo y devuelve la trama invalida. */
    private static CamposTrama invalida(String motivo) {
        System.out.println("  Trama: TRAMA NO VALIDA: " + motivo);
        return CamposTrama.invalida(motivo);
    }

    private Trama() { }
}
