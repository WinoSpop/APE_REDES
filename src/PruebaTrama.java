import java.util.Arrays;

/** Prueba de Checksum, CRC y Trama (sin Manchester). */
public class PruebaTrama {
    static int fallas = 0;

    static void chequea(String nombre, boolean ok) {
        System.out.println((ok ? "[OK]    " : "[FALLA] ") + nombre);
        if (!ok) fallas++;
    }

    static int[] bits(String s) {
        int[] r = new int[s.length()];
        for (int i = 0; i < r.length; i++) r[i] = s.charAt(i) - '0';
        return r;
    }

    public static void main(String[] args) {
        // Ejemplo del comentario de Checksum
        int[] ck = Checksum.calcular(bits("00000000000000010000000000000010"));
        chequea("checksum de ejemplo = 1111111111111100", Bits.aTexto(ck).equals("1111111111111100"));

        // Ejemplo del comentario de CRC: "123456789" con 8 bits por caracter
        StringBuilder sb = new StringBuilder();
        for (char c : "123456789".toCharArray()) {
            sb.append(Bits.aTexto(Bits.deEntero(c, 8)));
        }
        int[] crc = CRC.calcular(bits(sb.toString()));
        chequea("CRC de 123456789 = 0011000111000011", Bits.aTexto(crc).equals("0011000111000011"));

        // Trama completa con texto real
        String[] textos = {"A", "HOLA A", "0123456789"};
        for (String t : textos) {
            int[] datos = ConversorBits.textoABits(t);
            int[] trama = Trama.armar(datos);
            int esperado = 13 + Hamming.longitudPalabra(datos.length) + 16 + 16;
            chequea("\"" + t + "\": largo de trama " + trama.length + " = " + esperado, trama.length == esperado);
            CamposTrama c = Trama.leer(trama);
            chequea("\"" + t + "\": leer valida", c.valida && c.longitudCaracteres == t.length());
            int[] datosRx = Hamming.extraerDatos(c.palabraHamming);
            chequea("\"" + t + "\": datos recuperados iguales", Arrays.equals(datosRx, datos));
            chequea("\"" + t + "\": checksum ok", Checksum.verificar(datosRx, c.checksum));
            chequea("\"" + t + "\": crc ok", CRC.verificar(datosRx, c.crc));
            datosRx[2] ^= 1;
            chequea("\"" + t + "\": checksum detecta 1 bit danado", !Checksum.verificar(datosRx, c.checksum));
            chequea("\"" + t + "\": crc detecta 1 bit danado", !CRC.verificar(datosRx, c.crc));
        }

        // Tramas danadas: no deben lanzar excepcion
        int[] trama = Trama.armar(ConversorBits.textoABits("HOLA"));
        int[] t1 = trama.clone(); t1[3] ^= 1;
        chequea("bandera danada -> invalida", !Trama.leer(t1).valida);
        int[] t2 = trama.clone(); t2[8] ^= 1;
        chequea("sentido danado -> invalida", !Trama.leer(t2).valida);
        int[] t3 = trama.clone(); t3[9] ^= 1; // longitud
        chequea("longitud danada -> invalida", !Trama.leer(t3).valida);
        chequea("trama corta -> invalida", !Trama.leer(new int[5]).valida);
        chequea("trama null -> invalida", !Trama.leer(null).valida);
        chequea("trama con 1 bit de mas -> invalida", !Trama.leer(Arrays.copyOf(trama, trama.length + 1)).valida);

        // armar con datos malos
        try { Trama.armar(new int[10]); chequea("armar 10 bits lanza excepcion", false); }
        catch (IllegalArgumentException e) { chequea("armar 10 bits lanza excepcion", true); }
        try { Trama.armar(new int[77]); chequea("armar 77 bits lanza excepcion", false); }
        catch (IllegalArgumentException e) { chequea("armar 77 bits lanza excepcion", true); }

        System.out.println();
        System.out.println(fallas == 0 ? "TODO OK" : ("FALLAS: " + fallas));
    }
}
