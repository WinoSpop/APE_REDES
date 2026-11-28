import java.util.Arrays;

/**
 * Código de Hamming extendido: detecta hasta 2 errores y corrige 1.
 *
 * DUEÑA: Persona 1 (Jeremy Torosina).
 * La usan: Trama (Persona 2) y Receptor (Persona 3).
 *
 * Código base: el de Jeremy (emisorHamming y receptorHamming), con los nombres y los retornos del contrato.
 *
 * DISPOSICIÓN de la palabra (n bits de datos, r bits de control):
 *  - Posición 0: bit de paridad global (es lo que "extiende" el Hamming normal).
 *  - Posiciones 1 a n+r: Hamming clásico. Las posiciones 1, 2, 4, 8, 16, 32, 64 son bits de
 *    control; las demás llevan los datos en orden.
 *  - Paridad par en todo.
 * La longitud de la palabra es n + r + 1, donde r es el menor número que cumple 2^r >= n + r + 1.
 * Valores: 4 datos -> 8 bits, 7 datos -> 12 bits, 42 datos -> 49 bits, 70 datos -> 78 bits.
 *
 * Ejemplo para probar a mano (4 datos): datos {1,0,1,1} -> palabra {0,0,1,1,0,0,1,1}
 *      (posición 0 = paridad global; posiciones 1..7 = control,control,dato,control,dato,dato,dato)
 * Ejemplo completo: el texto "HOLA A" (42 bits) da esta palabra de 49 bits:
 *      0111000110001001011110011001000000101000001000001
 */
public class Hamming {

    /**
     * YA ESTÁ HECHA (la necesita Trama para saber dónde termina cada campo). No la modifiques.
     * Devuelve la longitud de la palabra Hamming extendida para nDatos bits de datos.
     */
    public static int longitudPalabra(int nDatos) {
        if (nDatos < 1) {
            throw new IllegalArgumentException("nDatos debe ser al menos 1");
        }
        int r = 1;
        while ((1 << r) < nDatos + r + 1) {
            r++;
        }
        return nDatos + r + 1;
    }

    /**
     * Mete los bits de control entre los datos y calcula la paridad global.
     * Imprime los pasos (el valor de cada bit de control y de la paridad global).
     *
     * @param datos bits del mensaje (de 1 a 70 bits)
     * @return palabra de longitud longitudPalabra(datos.length)
     */
    public static int[] codificar(int[] datos) {
        if (datos.length < 1 || datos.length > Constantes.MAX_BITS_DATOS) {
            throw new IllegalArgumentException("Hamming recibe de 1 a " + Constantes.MAX_BITS_DATOS
                    + " bits de datos y llegaron " + datos.length);
        }

        // ==> Se crea un arreglo que abarca todos los bits de la trama Hamming
        int[] tramaHamming = new int[longitudPalabra(datos.length)];

        //==> Se colocan los bits de los datos (se saltan las posiciones que son potencia de 2)
        int i = 1;
        for (int bit : datos) {
            while ((i & (i - 1)) == 0) {
                i++;
            }
            tramaHamming[i] = bit;
            i++;
        }

        // ==> Colocamos los bits de paridad.
        // ==> Cada bit de paridad p vigila las posiciones j donde (j & p) != 0.
        for (int p = 1; p < tramaHamming.length; p = p * 2) {
            int paridad = 0;
            for (int j = 0; j < tramaHamming.length; j++) {
                if ((j & p) != 0) {
                    paridad = paridad ^ tramaHamming[j];
                }
            }
            tramaHamming[p] = paridad;
            System.out.println("  Hamming: bit de control en la posicion " + p + " = " + paridad);
        }

        // ==> Agregamos el bit de paridad global
        int paridadGlobal = 0;
        for (int k = 0; k < tramaHamming.length; k++) {
            paridadGlobal = paridadGlobal ^ tramaHamming[k];
        }
        tramaHamming[0] = paridadGlobal;
        System.out.println("  Hamming: paridad global (posicion 0) = " + paridadGlobal);

        return tramaHamming;
    }

    /**
     * Revisa la palabra recibida, la corrige si puede y dice qué pasó.
     * Imprime los pasos (paridad global, posición señalada por los grupos y decisión).
     *
     * Los tres casos de ResultadoHamming:
     *  - SIN_ERROR:   nada que corregir (posicionError = -1).
     *  - CORREGIDO:   había 1 error y se corrigió (posicionError = índice del bit que estaba mal;
     *                 vale 0 si el dañado era la paridad global).
     *  - DOBLE_ERROR: 2 errores (o más): se detectan pero NO se corrigen. Los datos van tal como llegaron.
     *
     * @param palabra palabra recibida (su longitud la fija el mensaje original)
     */
    public static ResultadoHamming decodificar(int[] palabra) {
        // Solo comprueba que el largo sea posible (lanza IllegalArgumentException si no).
        cantidadDatos(palabra.length);

        //==> Copiamos el arreglo para no alterar la trama original.
        int[] trama = Arrays.copyOf(palabra, palabra.length);

        //==> Revisamos como se encuentra la paridad global, para detectar si hubo alguna falla general.
        int paridadGlobal = 0;
        for (int i = 0; i < trama.length; i++) {
            paridadGlobal ^= trama[i];
        }

        int posicionError = 0;
        //==> Revisamos cada grupo de paridad para detectar alguna falla en cada uno.
        for (int p = 1; p < trama.length; p = p * 2) {
            int paridad = 0;
            for (int i = 0; i < trama.length; i++) {
                if ((i & p) != 0) {
                    paridad ^= trama[i];
                }
            }

            //==> Sumamos los grupos que fallaron para sacar la posicion del error.
            if (paridad != 0) {
                posicionError += p;
            }
        }
        System.out.println("  Hamming: paridad global = " + paridadGlobal
                + ", posicion que indican los grupos = " + posicionError);

        //==> Se detecta (o no se detecta) el error para cada caso y se lo corrige.
        if (paridadGlobal == 0 && posicionError == 0) {
            System.out.println("  Hamming: trama recibida sin errores.");
            return new ResultadoHamming(extraerDatos(trama), ResultadoHamming.SIN_ERROR, -1);

        } else if (paridadGlobal == 1 && posicionError == 0) {
            System.out.println("  Hamming: bit afectado unicamente en la paridad global (posicion 0). Corrigiendo...");
            trama[0] ^= 1;
            System.out.println("  Hamming: error corregido.");
            return new ResultadoHamming(extraerDatos(trama), ResultadoHamming.CORREGIDO, 0);

        } else if (paridadGlobal == 1 && posicionError < trama.length) {
            System.out.println("  Hamming: se ha detectado un error en la posicion " + posicionError + ". Corrigiendo...");
            trama[posicionError] ^= 1;
            System.out.println("  Hamming: error corregido.");
            return new ResultadoHamming(extraerDatos(trama), ResultadoHamming.CORREGIDO, posicionError);

        } else if (paridadGlobal == 1) {
            // La paridad dice "cantidad impar de errores", pero los grupos apuntan a una posicion que
            // no existe: son 3 o mas errores. No hay forma de repararlo.
            System.out.println("  Hamming: los grupos apuntan a una posicion que no existe (" + posicionError
                    + "): hay varios errores. No se puede reparar.");
            return new ResultadoHamming(extraerDatos(palabra), ResultadoHamming.DOBLE_ERROR, -1);

        } else {
            System.out.println("  Hamming: se han detectado 2 errores. No se puede reparar.");
            return new ResultadoHamming(extraerDatos(palabra), ResultadoHamming.DOBLE_ERROR, -1);
        }
    }

    /**
     * Saca los bits de datos de la palabra SIN corregir nada y sin imprimir nada.
     * El Receptor lo usa para revisar Checksum y CRC con los datos tal como llegaron.
     *
     * La cantidad de datos se deduce del largo de la palabra. Si ese largo no corresponde a ninguna
     * cantidad de datos, lanza IllegalArgumentException.
     */
    public static int[] extraerDatos(int[] palabra) {
        int[] datos = new int[cantidadDatos(palabra.length)];
        int indice = 0;
        //==> Recorremos TODA la palabra; las posiciones que no son potencia de 2 son datos.
        for (int i = 1; i < palabra.length; i++) {
            if ((i & (i - 1)) != 0) {
                datos[indice] = palabra[i];
                indice++;
            }
        }
        return datos;
    }

    /** Dado el largo de una palabra Hamming, devuelve cuántos bits de datos lleva. */
    private static int cantidadDatos(int largoPalabra) {
        for (int n = 1; n <= Constantes.MAX_BITS_DATOS; n++) {
            if (longitudPalabra(n) == largoPalabra) {
                return n;
            }
        }
        throw new IllegalArgumentException("Una palabra de " + largoPalabra
                + " bits no corresponde a ninguna cantidad de datos de 1 a " + Constantes.MAX_BITS_DATOS);
    }

    private Hamming() { }
}
