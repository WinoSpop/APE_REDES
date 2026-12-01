# Diagramas de Flujo – Simulador de Capa Física y Enlace

Este documento detalla visualmente el funcionamiento interno del simulador de transmisión de datos en Java, abarcando desde la entrada del mensaje por el usuario hasta su decodificación, verificación y recuperación en el receptor.

> **Nota:** Los diagramas están escritos en formato **Mermaid**, por lo que se renderizan de forma nativa en GitHub, GitLab y editores compatibles con Markdown.

## Índice de Diagramas

1. [Diagrama general del funcionamiento del programa](#1-diagrama-general-del-funcionamiento-del-programa)
2. [Diagrama de conversión de texto a bits y de bits a texto](#2-diagrama-de-conversión-de-texto-a-bits-y-de-bits-a-texto)
3. [Diagrama del funcionamiento del Checksum](#3-diagrama-del-funcionamiento-del-checksum)
4. [Diagrama del funcionamiento del CRC](#4-diagrama-del-funcionamiento-del-crc)
5. [Diagrama del funcionamiento de Hamming extendido](#5-diagrama-del-funcionamiento-de-hamming-extendido)
6. [Diagrama del funcionamiento de Manchester diferencial](#6-diagrama-del-funcionamiento-de-manchester-diferencial)
7. [Diagrama de inyección de errores en el canal](#7-diagrama-de-inyección-de-errores-en-el-canal)
8. [Diagrama de recepción y recuperación del mensaje](#8-diagrama-de-recepción-y-recuperación-del-mensaje)
9. [Diagrama de comparación: transmisión sin errores y transmisión con errores](#9-diagrama-de-comparación-transmisión-sin-errores-y-transmisión-con-errores)
10. [Diagrama explicativo de la estructura de la trama y sus cabeceras](#10-diagrama-explicativo-de-la-estructura-de-la-trama-y-sus-cabeceras)

---

## 1. Diagrama general del funcionamiento del programa

```mermaid
flowchart TD
    Inicio([Inicio del Simulador]) --> E1[/Usuario ingresa mensaje de 1 a 10 caracteres ASCII/]

    subgraph EMISOR ["EMISOR"]
        direction TB
        E1 --> E2[Convertir texto a secuencia de bits: 7 bits por carácter]
        E2 --> E3[Generar mecanismos de control de errores a partir de los bits originales]
        E3 --> E3a[Calcular Hamming extendido]
        E3 --> E3b[Calcular Checksum 16 bits]
        E3 --> E3c[Calcular CRC 16 bits]
        E3a & E3b & E3c --> E4["Construir trama:<br/>Bandera | Sentido | Longitud | Palabra Hamming | Checksum | CRC"]
        E4 --> E5[Codificar trama completa con Manchester diferencial]
        E5 --> E6[/Señal generada: 160 niveles para trama de 80 bits/]
    end

    subgraph CANAL ["CANAL DE TRANSMISIÓN"]
        direction TB
        E6 --> C1[Recibir señal codificada en Manchester diferencial]
        C1 --> C2{¿Modo de transmisión<br/>con errores?}
        C2 -- Sí --> C3[Alterar uno o más niveles de la señal]
        C2 -- No --> C4[Mantener señal intacta]
        C3 --> C5[/Entregar señal resultante al receptor/]
        C4 --> C5
    end

    subgraph RECEPTOR ["RECEPTOR"]
        direction TB
        C5 --> R1[/Recibir niveles de la señal/]
        R1 --> R2[Decodificar Manchester diferencial y recuperar bits de la trama]
        R2 --> R3[Separar campos de la trama]
        R3 --> R4[Extraer bits originales del mensaje desde la palabra Hamming]
        R4 --> R5[Verificar Checksum]
        R5 --> R6[Verificar CRC]
        R6 --> R7[Verificar y decodificar Hamming extendido]
        R7 --> R8{¿Error de 1 bit<br/>corregible?}
        R8 -- Sí --> R9[Corregir bit erróneo]
        R8 -- No --> R10[Conservar bits extraídos]
        R9 --> R11[Obtener bits finales del mensaje]
        R10 --> R11
        R11 --> R12[Convertir bits finales a texto ASCII]
        R12 --> R13[/Mostrar mensaje recuperado y resultado de verificaciones/]
    end

    R13 --> Fin([Fin])
```

---

## 2. Diagrama de conversión de texto a bits y de bits a texto

```mermaid
flowchart TD
    subgraph PARTE_A ["Parte A: Conversión de texto a bits (Emisor)"]
        direction TB
        A1([Inicio Emisor]) --> A2[/Ingresar mensaje de texto/]
        A2 --> A3{¿Longitud entre 1 y 10<br/>caracteres ASCII válidos?}
        A3 -- No --> A2
        A3 -- Sí --> A4[Iniciar secuencia binaria vacía e índice i = 0]
        A4 --> A5{¿Quedan caracteres<br/>por recorrer?}
        A5 -- Sí --> A6[Obtener código ASCII del carácter actual]
        A6 --> A7[Convertir código ASCII a representación binaria de 7 bits]
        A7 --> A8[Concatenar grupo de 7 bits a la secuencia única]
        A8 --> A5
        A5 -- No --> A9[/Salida: Secuencia única de bits<br/>Ejemplo 'Hola' = 4 caracteres x 7 bits = 28 bits:<br/>H:1001000 | o:1101111 | l:1101100 | a:1100001/]
        A9 --> A10([Fin Parte A])
    end

    subgraph PARTE_B ["Parte B: Recuperación de bits a texto (Receptor - Etapa final)"]
        direction TB
        B1([Inicio Receptor]) --> B2[/Recibir bits finales del mensaje<br/>tras recuperación y corrección/]
        B2 --> B3[Dividir secuencia en grupos de 7 bits]
        B3 --> B4[Iniciar texto recuperado vacío]
        B4 --> B5{¿Quedan grupos<br/>de 7 bits?}
        B5 -- Sí --> B6[Convertir grupo de 7 bits a valor entero ASCII]
        B6 --> B7[Convertir valor ASCII a carácter]
        B7 --> B8[Concatenar carácter al texto recuperado]
        B8 --> B5
        B5 -- No --> B9[/Salida: Mensaje de texto recuperado/]
        B9 --> B10([Fin Parte B])
    end
```

---

## 3. Diagrama del funcionamiento del Checksum

```mermaid
flowchart TD
    subgraph EMISOR_CS ["Parte A: Cálculo del Checksum (Emisor)"]
        direction TB
        E1([Inicio]) --> E2[/Entrada: Bits originales del mensaje/]
        E2 --> E3[Determinar cantidad total de bits]
        E3 --> E4[Dividir datos en bloques de 16 bits]
        E4 --> E5{¿Último bloque tiene<br/>menos de 16 bits?}
        E5 -- Sí --> E6[Completar último bloque con ceros a la derecha]
        E5 -- No --> E7[Sumar todos los bloques de 16 bits]
        E6 --> E7
        E7 --> E8{¿Existe acarreo por<br/>encima de 16 bits?}
        E8 -- Sí --> E9[Acarreo circular: sumar acarreo al resultado de 16 bits]
        E9 --> E8
        E8 -- No --> E10[Obtener suma final de 16 bits]
        E10 --> E11[Aplicar complemento a uno: invertir cada bit 0↔1]
        E11 --> E12[/Obtener Checksum de 16 bits/]
        E12 --> E13[Almacenar Checksum como campo independiente en la trama]
        E13 --> E14([Fin])
    end

    subgraph RECEPTOR_CS ["Parte B: Verificación del Checksum (Receptor)"]
        direction TB
        R1([Inicio]) --> R2[/Entrada: Bits de datos recibidos y Checksum de la trama/]
        R2 --> R3[Dividir bits recibidos en bloques de 16 bits]
        R3 --> R4{¿Último bloque tiene<br/>menos de 16 bits?}
        R4 -- Sí --> R5[Completar último bloque con ceros a la derecha]
        R4 -- No --> R6[Sumar bloques con acarreo circular]
        R5 --> R6
        R6 --> R7[Aplicar complemento a uno para obtener Checksum recalculado]
        R7 --> R8{¿Checksum recalculado ==<br/>Checksum recibido en trama?}
        R8 -- Sí --> R9[/Informar: No se detectó error mediante Checksum/]
        R8 -- No --> R10[/Informar: Error detectado mediante Checksum<br/>Nota: Checksum solo detecta, no corrige bits/]
        R9 --> R11([Fin])
        R10 --> R11
    end
```

---

## 4. Diagrama del funcionamiento del CRC

```mermaid
flowchart TD
    subgraph EMISOR_CRC ["Parte A: Cálculo del CRC (Emisor)"]
        direction TB
        E1([Inicio]) --> E2[/Entrada: Bits originales del mensaje/]
        E2 --> E3["Cargar polinomio generador de 17 bits:<br/>10001000000100001 (genera CRC de 16 bits)"]
        E3 --> E4[Agregar 16 ceros al final de los bits originales]
        E4 --> E5[Iniciar división binaria desde el primer bit en 1]
        E5 --> E6[Aplicar operación XOR entre el segmento actual y el generador]
        E6 --> E7[Desplazar ventana hacia la derecha hasta el siguiente bit en 1]
        E7 --> E8{¿Quedan bits suficientes<br/>para dividir por el generador?}
        E8 -- Sí --> E6
        E8 -- No --> E9[/Obtener residuo final de 16 bits = CRC/]
        E9 --> E10[Almacenar CRC como campo independiente en la trama]
        E10 --> E11([Fin])
    end

    subgraph RECEPTOR_CRC ["Parte B: Verificación del CRC (Receptor)"]
        direction TB
        R1([Inicio]) --> R2[/Entrada: Bits de datos recibidos y CRC de la trama/]
        R2 --> R3["Cargar mismo generador: 10001000000100001"]
        R3 --> R4[Agregar 16 ceros al final de los bits recibidos]
        R4 --> R5[Ejecutar división binaria mediante operaciones XOR]
        R5 --> R6[Obtener residuo recalculado de 16 bits]
        R6 --> R7{¿CRC recalculado ==<br/>CRC almacenado en la trama?}
        R7 -- Sí --> R8[/Informar: No se detectó error mediante CRC/]
        R7 -- No --> R9[/Informar: Error detectado mediante CRC<br/>Nota: CRC solo detecta, no corrige datos/]
        R8 --> R10([Fin])
        R9 --> R10
    end
```

---

## 5. Diagrama del funcionamiento de Hamming extendido

```mermaid
flowchart TD
    subgraph EMISOR_HAM ["Parte A: Construcción de Hamming extendido (Emisor)"]
        direction TB
        E1([Inicio]) --> E2[/Entrada: Bits originales del mensaje<br/>Ejemplo: 28 bits de datos/]
        E2 --> E3[Determinar posiciones de paridad potencias de 2:<br/>Posiciones 1, 2, 4, 8, 16, 32]
        E3 --> E4[Insertar bits de datos en las posiciones que NO son de paridad]
        E4 --> E5[Calcular cada bit de control según sus combinaciones de bits]
        E5 --> E6[Insertar los 6 bits de control en sus posiciones respectivas]
        E6 --> E7[Calcular bit de paridad global sobre toda la palabra]
        E7 --> E8[Insertar bit de paridad global]
        E8 --> E9[/Palabra Hamming extendida lista<br/>Ejemplo: 28 datos + 6 control + 1 global = 35 bits/]
        E9 --> E10[Almacenar palabra Hamming en la trama]
        E10 --> E11([Fin])
    end

    subgraph RECEPTOR_HAM ["Parte B: Verificación y corrección de Hamming (Receptor)"]
        direction TB
        R1([Inicio]) --> R2[/Entrada: Palabra Hamming recibida/]
        R2 --> R3[Recalcular paridades de los grupos correspondientes]
        R3 --> R4[Obtener síndrome binario posición asociada al error]
        R4 --> R5[Verificar bit de paridad global]
        R5 --> R6{Evaluar síndrome y<br/>paridad global}
        R6 -- "Síndrome = 0 y<br/>Paridad global OK" --> R7[/Sin error detectable por Hamming/]
        R6 -- "Error de 1 bit<br/>corregible" --> R8[Localizar posición indicada por el síndrome e invertir el bit]
        R6 -- "Síndrome != 0 y<br/>Paridad global OK<br/>(Error múltiple)" --> R9[/Informar error múltiple no corregible<br/>No se garantiza recuperación/]
        R7 --> R10[Extraer bits de datos excluyendo posiciones de control y paridad global]
        R8 --> R10
        R9 --> R10
        R10 --> R11[/Salida: Bits de datos recuperados/]
        R11 --> R12([Fin])
    end
```

---

## 6. Diagrama del funcionamiento de Manchester diferencial

```mermaid
flowchart TD
    subgraph CODIF ["Parte A: Codificación Manchester diferencial (Emisor)"]
        direction TB
        E1([Inicio]) --> E2[/Entrada: Trama completa de bits<br/>Ejemplo: 80 bits/]
        E2 --> E3[Inicializar nivel previo = 1]
        E3 --> E4{¿Quedan bits<br/>en la trama?}
        E4 -- Sí --> E5[Leer bit actual]
        E5 --> E6{¿Bit actual == 0?}
        E6 -- Sí --> E7[Cambiar nivel al inicio del intervalo<br/>Primer nivel = opuesto al nivel previo]
        E6 -- No --> E8[Mantener nivel al inicio del intervalo<br/>Primer nivel = igual al nivel previo]
        E7 --> E9[Aplicar transición obligatoria a mitad del intervalo<br/>Segundo nivel = opuesto al primer nivel]
        E8 --> E9
        E9 --> E10[Concatenar par de niveles a la señal]
        E10 --> E11[Actualizar nivel previo = segundo nivel]
        E11 --> E4
        E4 -- No --> E12[/Salida: Señal Manchester diferencial completa<br/>Ejemplo: 80 bits -> 160 niveles/]
        E12 --> E13([Fin])
    end

    subgraph DECODIF ["Parte B: Decodificación Manchester diferencial (Receptor)"]
        direction TB
        R1([Inicio]) --> R2[/Entrada: Señal de niveles Manchester diferencial/]
        R2 --> R3[Inicializar nivel previo = 1 y agrupar niveles en pares]
        R3 --> R4{¿Quedan pares<br/>de niveles?}
        R4 -- Sí --> R5[Leer par actual: nivel1, nivel2]
        R5 --> R6{¿Hay transición a mitad?<br/>nivel1 != nivel2}
        R6 -- No --> R7[/Generar advertencia: par de niveles inválido sin transición media/]
        R6 -- Sí --> R8{¿Hubo cambio al inicio?<br/>nivel1 != nivel previo}
        R7 --> R8
        R8 -- Sí --> R9[Recuperar bit = 0]
        R8 -- No --> R10[Recuperar bit = 1]
        R9 --> R11[Concatenar bit recuperado y actualizar nivel previo = nivel2]
        R10 --> R11
        R11 --> R4
        R4 -- No --> R12[/Salida: Trama binaria recibida/]
        R12 --> R13([Fin])
    end
```

---

## 7. Diagrama de inyección de errores en el canal

```mermaid
flowchart TD
    Inicio([Inicio Canal]) --> C1[/Recibir señal Manchester diferencial generada por el emisor/]
    C1 --> C2{Seleccionar modo<br/>de transmisión}
    C2 -- "Transmisión sin errores" --> C3[Mantener señal intacta sin modificaciones]
    C2 -- "Transmisión con errores" --> C4[/Usuario ingresa posición o posiciones de niveles a alterar/]
    C4 --> C5{¿Posiciones dentro del<br/>rango válido de la señal?}
    C5 -- No --> C6[/Mostrar error de rango y solicitar nuevamente/]
    C6 --> C4
    C5 -- Sí --> C7["Alterar nivel(es) en la señal codificada<br/>Invertir valor: 0 → 1 ó 1 → 0<br/>(No se altera el texto original directamente)"]
    C7 --> C8[Generar nueva señal con niveles alterados<br/>Puede afectar interpretación de bits al decodificar]
    C3 --> C9[/Entregar señal resultante al receptor/]
    C8 --> C9
    C9 --> Fin([Fin Canal])
```

---

## 8. Diagrama de recepción y recuperación del mensaje

```mermaid
flowchart TD
    Inicio([Inicio Receptor]) --> R1[/Recibir señal Manchester diferencial/]
    R1 --> R2[Decodificar Manchester diferencial]
    R2 --> R3[Recuperar secuencia binaria de la trama]
    R3 --> R4["Leer y separar campos de la trama:<br/>Bandera | Sentido | Longitud | Palabra Hamming | Checksum | CRC"]
    R4 --> R5[Extraer bits de datos recibidos desde la palabra Hamming]
    R5 --> R6[1. Recalcular y verificar Checksum]
    R6 --> R7[2. Recalcular y verificar CRC]
    R7 --> R8[3. Verificar y decodificar Hamming extendido]
    R8 --> R9{¿Hamming identifica<br/>error corregible?}
    R9 -- Sí --> R10[Aplicar corrección del bit erróneo]
    R9 -- No --> R11[Mantener bits extraídos]
    R10 --> R12[Obtener bits finales recuperados]
    R11 --> R12
    R12 --> R13[Convertir bits finales a texto ASCII]
    R13 --> R14[/Mostrar mensaje recuperado/]
    R14 --> R15[/Mostrar resumen de resultados: Checksum, CRC y Hamming/]
    R15 --> Fin([Fin Receptor])
```

---

## 9. Diagrama de comparación: transmisión sin errores y transmisión con errores

```mermaid
flowchart TD
    subgraph ESC_A ["Escenario A: Transmisión sin errores"]
        direction TB
        A1[/Mensaje original/] --> A2[Conversión a bits]
        A2 --> A3[Construcción de la trama]
        A3 --> A4[Codificación Manchester diferencial]
        A4 --> A5[Canal: Transmisión sin alteraciones]
        A5 --> A6[Decodificación Manchester sin anomalías]
        A6 --> A7[Verificación Checksum: OK]
        A7 --> A8[Verificación CRC: OK]
        A8 --> A9[Verificación Hamming: Sin error]
        A9 --> A10[/Recuperación del mensaje original<br/>Resultado: No se detectaron errores/]
    end

    subgraph ESC_B ["Escenario B: Transmisión con error (Ejemplo de ejecución)"]
        direction TB
        B1[/Mensaje original/] --> B2[Conversión a bits]
        B2 --> B3[Construcción de la trama]
        B3 --> B4[Codificación Manchester diferencial]
        B4 --> B5["Canal: Alteración en el NIVEL 50 de la señal"]
        B5 --> B6["Decodificación Manchester:<br/>Advertencia por pareja inválida en el BIT 25"]
        B6 --> B7[Recuperación de bits recibidos con alteración]
        B7 --> B8[Verificación Checksum: Discrepancia detectada]
        B8 --> B9[Verificación CRC: Discrepancia detectada]
        B9 --> B10["Verificación Hamming:<br/>Identifica y corrige error en POSICIÓN 12 de su palabra"]
        B10 --> B11[/Recuperación del mensaje original<br/>Resultado: Alteración detectada y corregida por Hamming/]
    end
```

> **Aclaración visual sobre las posiciones en el Escenario B:** Cada número pertenece a una capa o representación distinta del simulador:
> * **Posición 50:** Índice de un **nivel** dentro de la señal física Manchester diferencial (160 niveles).
> * **Posición 25:** Índice del **bit** afectado dentro de la trama binaria decodificada (80 bits).
> * **Posición 12:** Índice del **bit** dentro de la palabra Hamming extendida (35 bits) donde el síndrome localiza y corrige el error.

---

## 10. Diagrama explicativo de la estructura de la trama y sus cabeceras

```mermaid
flowchart LR
    subgraph TRAMA ["Estructura consecutiva de la trama (Ejemplo de 4 caracteres = 80 bits totales)"]
        direction LR
        F1["<b>1. Bandera (Flag)</b><br/>8 bits<br/>Valor: 01111110"] --> F2["<b>2. Sentido</b><br/>1 bit<br/>Valor: 1"]
        F2 --> F3["<b>3. Longitud</b><br/>4 bits<br/>Valor: 0100 (4 chars)"]
        F3 --> F4["<b>4. Palabra Hamming extendido</b><br/>35 bits<br/>(28 datos + 6 control + 1 global)"]
        F4 --> F5["<b>5. Checksum</b><br/>16 bits<br/>Suma 16b + Comp. a 1"]
        F5 --> F6["<b>6. CRC</b><br/>16 bits<br/>Residuo división XOR"]
    end
```

### Función de cada campo dentro de la trama

| Orden | Campo | Tamaño | Valor (ejemplo 4 chars) | Función en la transmisión |
| :--- | :--- | :--- | :--- | :--- |
| **1** | **Bandera (Flag)** | 8 bits | `01111110` | Patrón fijo de referencia ubicado al inicio para identificar el comienzo de la trama. |
| **2** | **Sentido** | 1 bit | `1` | Indica el sentido de la transmisión definido por el programa inmediatamente después de la bandera. |
| **3** | **Longitud** | 4 bits | `0100` | Indica la cantidad de caracteres del mensaje (en el ejemplo, 4 caracteres), permitiendo al receptor saber cuántos datos esperar. |
| **4** | **Palabra Hamming extendido** | 35 bits | 28 datos + 6 control + 1 global | Transporta los bits del mensaje junto con sus bits de paridad para detectar y corregir errores de 1 bit (y detectar errores múltiples). |
| **5** | **Checksum** | 16 bits | Calculado sobre datos | Campo independiente obtenido por suma de bloques de 16 bits y complemento a uno; verifica la integridad de los datos recibidos. |
| **6** | **CRC** | 16 bits | Calculado sobre datos | Campo independiente obtenido mediante división binaria XOR con el polinomio generador; detecta alteraciones ocurridas en el canal. |
| **Total** | **Trama completa** | **80 bits** | — | Secuencia binaria completa que se entrega al codificador Manchester diferencial (generando 160 niveles). |