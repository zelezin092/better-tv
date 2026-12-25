<h1 align="center">better-tv</h1>

<p align="center"><b>Una pantalla de inicio bonita, el tiempo y un asistente de voz para tu TV stick con Android.</b><br>
Sin root y con un instalador que hace preguntas sencillas.</p>

<p align="center"><a href="README.md">English</a> · <a href="README.fr.md">Français</a> · <a href="README.pt.md">Português</a> · <b>Español</b></p>

<p align="center">
<a href="#dispositivos-compatibles">Dispositivos compatibles</a> ·
<a href="#instalar">Instalar</a> ·
<a href="#funciones">Funciones</a> ·
<a href="#preguntas-frecuentes">Preguntas</a> ·
<a href="#privacidad">Privacidad</a> ·
<a href="#límites">Límites</a> ·
<a href="CHANGELOG.md">Novedades (en inglés)</a> ·
<a href="https://github.com/zelezin092/better-tv/releases">Descargas</a>
</p>

![better-tv en la TV: la pantalla de inicio, una pregunta al asistente y las ventanas a París, Nueva York y Tokio](images/demo.webp)

> [!IMPORTANT]
> **Este proyecto está hecho con «vibe coding».** El asistente, el instalador, esta página y los cambios en las otras dos apps los escribió una
> inteligencia artificial, Claude Code.
>
> - Se probó en **un solo dispositivo**: un Xiaomi TV Stick 4K de 1.ª generación, con Android 11.
> - Las tres apps se abrieron y se revisaron en esa TV. El **instalador** de Windows también se ejecutó en ella, pero solo sobre las
>   apps que ya estaban. La primera instalación en una TV limpia, Mac, Linux y Fire TV solo se probaron con dispositivos simulados.
> - Puede tener errores. **Úsalo bajo tu propia responsabilidad.**
> - ¿No te gustó? El archivo **`UNDO`** quita las apps y devuelve la pantalla y el asistente de antes.

## Dispositivos compatibles

| Dispositivo | ¿Funciona? | Qué esperar |
|---|---|---|
| **Xiaomi TV Stick 4K, 1.ª generación** (Android 11) | ✅ Probado | Todo |
| Otros con **Android TV o Google TV, Android 9 o posterior**. Ejemplos: Mi TV Stick, Chromecast con Google TV, onn, Realme, TCL | 🟡 Debería funcionar, no probado | Todo, pero algunos con Google TV no dejan cambiar la pantalla de inicio. En Android 9, el asistente se abre desde la lista de apps, no con el botón del micrófono |
| Android TV con **Android 8** | 🟡 Debería funcionar en parte, no probado | Solo pantalla de inicio y tiempo, sin asistente |
| **Fire TV con Fire OS 7 u 8** | 🟡 Debería funcionar en parte, no probado | Pantalla de inicio, tiempo y asistente con preguntas **escritas**. Mira [los límites del Fire TV](#fire-tv) |
| Cajas con Android común, sin Android TV | 🟡 Quizás, en parte | El instalador pregunta antes de seguir |
| Fire TV con **Fire OS 6 o anterior** | ❌ No | Su Android es demasiado antiguo |
| Fire TV con **Vega OS**: Fire TV Stick 4K Select (2025) y Fire TV Stick HD (2026) | ❌ No | No ejecuta apps de Android. La versión de su software empieza por 1 |
| Roku, Apple TV, TV Samsung (Tizen) y LG (webOS) | ❌ No | No usan Android |

**Cómo ver la versión:** en la TV, abre **Configuración → Sistema → Información**. En algunos dispositivos es **Configuración → Preferencias del
dispositivo → Información**. En un Fire TV es **Configuración → Mi Fire TV → Acerca de**.

¿Lo usaste en otro dispositivo? [Cuéntanos si funcionó](https://github.com/zelezin092/better-tv/issues/new/choose). Ayuda mucho.

## Instalar

Lleva unos 15 minutos. No necesitas saber programar ni usar cables. Vas a necesitar:

- un **PC**. Los pasos muestran Windows; en Mac y Linux solo cambia [la forma de abrirlo](#mac-y-linux);
- el **control remoto** de la TV;
- el PC y la TV **en la misma red Wi-Fi**.

El instalador habla español cuando el ordenador está en español. Las imágenes son dibujos, en inglés, con números de ejemplo. En tu TV los nombres pueden cambiar un poco.

### 1. Descárgalo en el PC

En la parte de arriba de [la página del proyecto](https://github.com/zelezin092/better-tv), haz clic en el botón verde **Code** y luego en **Download
ZIP**. Las versiones anteriores están en [la página de descargas](https://github.com/zelezin092/better-tv/releases).

![Página del proyecto: primero clic en Code, después clic en Download ZIP](images/install/1-download.jpg)

### 2. Extráelo y abre INSTALL

1. Haz clic derecho en el archivo descargado y elige **Extraer todo**.
2. Abre la carpeta que aparece. Si dentro hay otra carpeta con el mismo nombre, ábrela también.
3. Haz doble clic en **INSTALL**.

![Clic derecho en el ZIP para extraerlo y doble clic en INSTALL](images/install/2-extract.jpg)

Windows puede mostrar un aviso azul, porque el archivo vino de internet. Si confías en el proyecto, haz clic en **Más información** y luego en **Ejecutar
de todas formas**.

![Aviso de Windows: clic en Más información y luego en Ejecutar de todas formas](images/install/2-windows-warning.jpg)

### 3. Responde las dos primeras preguntas

Se abre una ventana negra con texto. Es normal. Para responder, escribe **S** (sí) o **N** (no) y pulsa **Enter**.

1. **¿Descargarlo ahora?** Es un programa gratuito de Google, de unos 8 MB, que permite al PC hablar con la TV. Escribe **S**. Solo
   aparece la primera vez.
2. **¿El dispositivo es un Fire TV de Amazon?** Escribe **S** si lo es. Para cualquier otro, escribe **N**.

![Ventana del instalador que pregunta si el dispositivo es un Fire TV](images/install/3-is-it-fire-tv.jpg)

A partir de aquí, sigue solo el camino de tu dispositivo:

| Camino | Para quién es |
|---|---|
| **A** | Android TV o Google TV con la opción **Depuración inalámbrica** |
| **B** | Android TV o Google TV que solo tiene **Depuración por USB** |
| **C** | Fire TV |

¿No sabes si es A o B? Lo descubres en el próximo paso.

### 4. En la TV, activa la depuración

La «depuración» es el permiso que deja al PC instalar apps en la TV. Viene oculta. Al final, el instalador ofrece desactivarla.

#### Caminos A y B: Android TV y Google TV

1. Abre **Configuración → Sistema → Información**.
2. Baja hasta **Compilación del SO Android TV** (o **Compilación**, o **Número de compilación**) y pulsa OK **7 veces seguidas**.

![Pantalla de información de la TV: pulsar OK siete veces en la compilación del sistema](images/install/4-developer-mode.jpg)

3. Pulsa **Atrás** una vez y abre **Opciones para desarrolladores**.
4. Recorre la lista y mira qué opción tiene tu TV. En el PC, escribe **1** para la depuración inalámbrica o **2** para la depuración por USB. Si están las
   dos, elige **1**.

![Opciones para desarrolladores: con depuración inalámbrica escribe 1, solo con depuración por USB escribe 2](images/install/4-which-option.jpg)

#### Camino C: Fire TV

1. Abre **Configuración → Mi Fire TV → Acerca de**.
2. Mira la **versión del software**. Si dice **Vega OS** o empieza por **1**, detente aquí: ese modelo no ejecuta apps de Android.
3. En el primer elemento de la lista, el nombre del dispositivo, pulsa el botón central **7 veces**.
4. Pulsa **Atrás**, abre **Opciones para desarrolladores** y activa la **Depuración ADB**.

![Fire TV: pulsar siete veces en el nombre del dispositivo y activar la depuración ADB](images/install/4-fire-tv.jpg)

### 5. Conecta el PC con la TV

#### Camino A: escribiste 1

1. En la TV, abre **Depuración inalámbrica** y activa el interruptor.
2. Elige **Vincular dispositivo con código de vinculación** y deja esa pantalla abierta.

![Pantalla de depuración inalámbrica: activar el interruptor y abrir el código de vinculación](images/install/5-wireless-debugging.jpg)

3. En el PC, escribe la **dirección IP y el puerto**, con los dos puntos incluidos. Después escribe el **código de 6 dígitos**.

![Escribir en el PC la dirección y el código que muestra la TV](images/install/5-code.jpg)

Si el PC pide **otra dirección**, pulsa Atrás una vez en la TV y escribe la que aparece en la pantalla **Depuración inalámbrica**. Su final es distinto
del de la primera.

#### Camino B: escribiste 2

1. En la TV, activa la **Depuración por USB**. No hace falta ningún cable.
2. Busca la dirección IP de la TV en **Configuración → Red e Internet → (tu Wi-Fi)** y escríbela en el PC.
3. Mira la TV: marca **Permitir siempre** y elige **Permitir**.

![Escribir la dirección IP en el PC y elegir Permitir en la TV](images/install/5-permission.jpg)

#### Camino C: Fire TV

1. Busca la dirección IP en **Configuración → Mi Fire TV → Acerca de → Red** y escríbela en el PC.
2. Mira la TV: marca **Permitir siempre** y elige **OK**.

![Fire TV: dirección IP en la pantalla Red, escrita en el PC, y el permiso en la TV](images/install/5-fire-tv.jpg)

### 6. Responde las preguntas

Comprueba que el nombre que aparece es el de tu dispositivo. El instalador coloca las apps y pregunta antes de activar cada cosa.

#### Caminos A y B: Android TV y Google TV

![Preguntas del instalador: confirmar la TV, activar los botones y cambiar el asistente](images/install/6-questions.jpg)

Si la TV pregunta qué pantalla de inicio usar, elige **Home** (**Inicio** en una TV en español) y luego **Siempre**.

Algunas preguntas dependen de la versión de Android: la de cambiar el asistente solo aparece a partir de Android 10.

#### Camino C: Fire TV

El instalador pide una prueba: abre cualquier app en la TV y pulsa el botón **Inicio** (la casita). Primero aparece la pantalla de Amazon, y la nueva
intenta abrirse justo después. En el PC, responde si apareció.

![Fire TV: pulsar el botón Inicio y responder si apareció la nueva pantalla](images/install/6-fire-tv.jpg)

¿No apareció? Escribe **N**. Abre la nueva pantalla desde la lista de apps, donde se llama **Inicio**. Lo demás funciona.

### 7. Añade la clave del asistente (opcional)

**¿Android 8?** Este paso no aparece, porque el asistente no funciona en él. Ve al paso 8.

La clave es una contraseña que permite al asistente usar la inteligencia artificial de una empresa. **Si dudas, elige 1, Gemini, de Google: es gratis.**
Mira [las otras empresas](#otras-empresas-de-ia).

1. Escribe el número de la empresa. El instalador abre su sitio. Para Gemini es <https://aistudio.google.com/apikey>. Entra con tu cuenta.
2. Haz clic en **Create API key** (crear clave de API) y copia la clave. **No añadas una tarjeta ni actives la facturación.**
3. Vuelve a la ventana del instalador, haz clic derecho en ella para pegar (en Mac y Linux, pega como siempre) y pulsa **Enter**.

![Crear la clave en el sitio de Google y pegarla en la ventana del instalador](images/install/7-key.jpg)

¿Ahora no? Escribe **N**. El volumen, abrir apps, los temporizadores y las notas funcionan sin la clave. Para añadirla más tarde, abre `CHANGE-KEY`.

### 8. Cierra la puerta y disfruta

El instalador ofrece desactivar la depuración. Responde **S**: solo hacía falta para instalar.

![El instalador desactiva la depuración y muestra que terminó](images/install/8-close.jpg)

Pulsa el botón **Inicio** del control. Tu TV debería verse más o menos así, en el idioma de tu TV:

![Pantalla de inicio terminada, con reloj, tiempo y apps](images/home.jpg)

Ahora:

- Abre la app **El tiempo** y comprueba la ciudad. Se deduce de tu dirección de internet y puede ser una vecina: **Cambiar ciudad** lo corrige.
- **¿Cambiaste el asistente?** Pulsa el botón del micrófono, da el permiso y di «sube el volumen».
- **¿Android 9, o no lo cambiaste?** Abre la app **Agente** desde la lista de apps y pide lo mismo.
- **¿Fire TV?** Abre la app **Agente**, elige **Escribir** y pide «abre YouTube».
- ¿Falta una app en la nueva pantalla? Pulsa el botón de los cuadraditos, arriba, y añádela. Es común en el Fire TV y en las cajas.
- Para cambiar el idioma o el aspecto, abre **Ajustes del lanzador**, en la parte de arriba. «Lanzador» es el nombre técnico de la pantalla de inicio.

Si algo falla a mitad de camino, abre `INSTALL` otra vez. Repetirlo no causa ningún daño.

### Los cuatro archivos

| Archivo | Para qué sirve |
|---|---|
| `INSTALL` | Pone todo en la TV |
| `CHANGE-KEY` | Añade o cambia la clave del asistente, o cambia de empresa |
| `PHOTOS` | Envía tus propias imágenes a la TV, para el fondo y el protector de pantalla, o las quita de allí |
| `UNDO` | Quita todo y devuelve la pantalla y el asistente de antes |

El instalador habla inglés, francés, portugués o español, según el idioma del ordenador. En Mac y Linux, los archivos terminan en `.sh`.

**¿Versión nueva?** Descarga el proyecto otra vez, copia la subcarpeta `data` de la carpeta antigua a la nueva y abre `INSTALL`. Los ajustes, las
notas y la clave se quedan en la TV. La pantalla de inicio avisa cuando hay una versión nueva.

Guarda la carpeta del proyecto en el PC. La subcarpeta `data`, creada por el instalador, recuerda cómo estaba tu TV antes. No envíes esa subcarpeta a
nadie.

### Qué hace el instalador en la TV

- Instala las apps: pantalla de inicio, tiempo y asistente. **No borra ni desactiva nada** de lo que ya está ahí.
- Pone la nueva pantalla en el botón **Inicio**, si la TV lo permite. En un Fire TV, pregunta antes.
- Pregunta antes de activar los botones del control, cambiar el asistente y desactivar la depuración.
- Descarga en el PC un programa de Google (`platform-tools`), si lo permites. Queda solo en la carpeta del proyecto.

### Mac y Linux

Las preguntas y los pasos en la TV son los mismos. Solo cambia la forma de abrir los archivos:

1. Descarga el ZIP y extráelo.
2. Abre la **Terminal**, escribe `cd ` con un espacio al final, arrastra la carpeta del proyecto a la ventana y pulsa **Enter**.
3. Escribe esto y pulsa **Enter**:

```sh
bash INSTALL.sh
```

Para enviar fotos, usa `bash PHOTOS.sh`. Para cambiar la clave, usa `bash CHANGE-KEY.sh`; para deshacer, `bash UNDO.sh`. Si ya tienes el `adb` de Google, se usa ese. Si no, el instalador ofrece
descargarlo. En un ordenador Linux con procesador ARM, instala antes el paquete `adb` de tu sistema.

## Funciones

### Pantalla de inicio

- Panel bajo el reloj: tiempo, marea, agenda, feriados, cotización de monedas, noticias y notas. Las noticias pueden ser de **tu ciudad**, y los feriados y la moneda son los de tu país.
- Tú eliges qué hace cada botón del control. Encendido, volumen, flechas y OK no cambian.
- Protector de pantalla con 18 escenas. Siete son ventanas a una ciudad: **Recife, São Paulo, Nueva York, Toronto, París, Londres y Tokio**. Siguen la hora
  de tu TV, la luna y la lluvia de afuera. El reloj tiene cuatro estilos: Clásico, Apilado, De agujas y De láminas.
- Fuegos artificiales con las flechas del control y cuenta atrás para Año Nuevo.
- Un acuario donde los peces vienen cuando OK suelta comida, y el juego de la serpiente con las flechas.
- Tus propias imágenes como fondo y en el protector de pantalla. Abre `PHOTOS` en el ordenador; después elige **Mis fotos** en **Ajustes del lanzador → Fondo**. Caben 200.

![Ventanas a París, Nueva York y Tokio](images/city-windows.jpg)

| | |
|---|---|
| ![Protector de pantalla Ventana a Recife, de día](images/window-on-recife.jpg) | ![Fuegos artificiales con las palabras Happy 2027](images/new-year.jpg) |
| ![Ajustes de la línea bajo el reloj](images/clock-panel.jpg) | ![Ajustes del protector de pantalla](images/screensaver.jpg) |

### Asistente

En la TV, la app se llama **Agente**, en todos los idiomas. Habla con el botón del micrófono. En un Fire TV, y en los dispositivos donde no se puede usar
el micrófono, el botón **Hablar** se convierte en **Escribir** y escribes la pregunta.

| Pide | Qué pasa | ¿Necesita la clave? |
|---|---|---|
| «sube el volumen», «abre YouTube» | Se hace al momento, sin IA | No |
| «avísame en 12 minutos», «apaga la TV en 30 minutos» | Un temporizador encima de cualquier app | No |
| «qué hora es», «qué tiempo hace», «cuánto es 12 por 8» | Respuesta al momento, sin IA. El tiempo viene de la app del tiempo | No |
| «anota comprar café» | Una nota en la pantalla de inicio | No |
| «protector de pantalla Tokio», «siguiente fondo de pantalla» | El aspecto de la TV cambia al momento, sin IA | No |
| «canal sorpresa» | Una búsqueda sorpresa en YouTube | No |
| «quiz sobre fútbol» | Un juego de preguntas para dos equipos | Sí |
| «cuéntame un cuento sobre un velero» | Un cuento contado a oscuras | Sí |
| cualquier otra pregunta | Una respuesta de la IA elegida, con una búsqueda de noticias si hace falta | Sí |

| | |
|---|---|
| ![Juego de preguntas para dos equipos](images/quiz.jpg) | ![Lista de empresas de IA en la configuración del asistente](images/ai-company.jpg) |

### Otras empresas de IA

El asistente viene listo para Gemini y acepta claves de otras empresas. Abre `CHANGE-KEY`, elige la empresa y pega su clave. Las claves se guardan una al
lado de la otra: para cambiar entre ellas, abre la app **Agente** y usa **Configuración → Empresa de la IA**.

| Empresa | Costo | Dónde crear la clave |
|---|---|---|
| **Gemini, de Google** (recomendada) | Gratis, con límites | <https://aistudio.google.com/apikey> |
| NVIDIA | Gratis, con límites | <https://build.nvidia.com/settings/api-keys> |
| Groq | Gratis, con límites | <https://console.groq.com/keys> |
| OpenRouter | En la TV solo aparecen los modelos gratuitos | <https://openrouter.ai/settings/keys> |
| Cerebras | De pago; da algo de crédito para empezar | <https://cloud.cerebras.ai> |
| Mistral | De pago | <https://console.mistral.ai/api-keys> |
| OpenAI | De pago | <https://platform.openai.com/api-keys> |
| DeepSeek | De pago | <https://platform.deepseek.com/api_keys> |
| xAI | De pago | <https://console.x.ai> |

Comprobado en diciembre de 2026; los precios y límites cambian, así que mira cada sitio. **Solo Gemini se usó de verdad.** Las demás pasaron pruebas con
respuestas simuladas, sin una clave real.

### El tiempo

El tiempo de ahora, el de los próximos días y la marea en ciudades costeras. No hace falta ninguna cuenta.

La ciudad se encuentra sola la primera vez, y **Cambiar ciudad → Encontrar mi ciudad** la busca de nuevo. La misma ciudad sirve para las noticias locales
de la pantalla de inicio (**Ajustes del lanzador → Línea bajo el reloj → Tema de las noticias → Mi ciudad**) y para el asistente, así que «¿qué noticias
hay de mi ciudad?» funciona.

### 12 idiomas

En **Ajustes del lanzador → Idioma**, una sola elección cambia la pantalla de inicio, el tiempo y el asistente, que pasa a escuchar y hablar en ese
idioma: portugués, inglés, español, árabe, chino simplificado, coreano, japonés, francés, alemán, italiano, ruso y turco. **El mismo de la TV** sigue el
idioma del dispositivo. En árabe, las pantallas van de derecha a izquierda.

## Preguntas frecuentes

<details><summary><b>¿Dónde están las «Opciones para desarrolladores»?</b></summary>

Vienen ocultas. En la TV, abre **Configuración → Sistema → Información** (en algunos dispositivos, **Preferencias del dispositivo → Información**), baja
hasta **Compilación del SO Android TV** y pulsa OK **7 veces**. Luego pulsa Atrás: la opción aparece en la lista. En un Fire TV, pulsa 7 veces en el
nombre del dispositivo, en **Mi Fire TV → Acerca de**.

</details>

<details><summary><b>«La TV no respondió» o «no parece una TV»</b></summary>

Revisa el Wi-Fi, la dirección y que la depuración siga activada. Si nunca responde, puede que el dispositivo no acepte la instalación por la red:
cierra la ventana, no se cambió nada. El instalador también rechaza los dispositivos que dicen tener teléfono, para no tocar nunca un teléfono por
error. Algunas cajas caen en esa regla y no se pueden usar.

</details>

<details><summary><b>¿Qué es la «dirección IP»?</b></summary>

Es el número de tu TV dentro de tu Wi-Fi, como `192.168.1.50`. Con la **Depuración inalámbrica**, aparece en la propia pantalla de la TV, con un final
después de los dos puntos, como `192.168.1.50:37123`. Escríbelo completo y usa el número de **tu** TV.

</details>

<details><summary><b>El código no funcionó</b></summary>

El código y el final de la dirección cambian cada vez que se abre la pantalla. Déjala abierta mientras escribes. Si la cerraste, ábrela de nuevo y usa los
números nuevos. Comprueba también que el PC no esté en la red de invitados ni usando una VPN.

</details>

<details><summary><b>El botón Inicio sigue abriendo la pantalla antigua</b></summary>

Algunos dispositivos con Google TV solo aceptan su propia pantalla. El instalador te avisa cuando eso pasa. La nueva pantalla queda en la lista de apps,
donde se llama **Inicio**, y el asistente y el tiempo funcionan igual. Para el Fire TV, mira [los límites](#fire-tv).

</details>

<details><summary><b>¿Qué es la «clave»? ¿Cuesta dinero?</b></summary>

Es una contraseña que da al asistente acceso a una inteligencia artificial. La de Gemini, de Google, es gratis: no añadas una tarjeta ni actives la
facturación. [Otras empresas](#otras-empresas-de-ia) también funcionan, algunas de pago. No envíes la clave a nadie. Al pegarla, es normal ver solo
`***`.

</details>

<details><summary><b>El tiempo muestra otra ciudad</b></summary>

La ciudad se deduce de tu dirección de internet, y algunos proveedores responden desde otra. Abre la app **El tiempo** en la TV, elige **Cambiar ciudad** y
escribe la tuya. Las noticias y el asistente la siguen.

</details>

<details><summary><b>Quiero cambiar la clave o deshacer, y la TV no se conecta</b></summary>

Al final de la instalación la depuración se desactiva, por seguridad. `CHANGE-KEY` y `UNDO` muestran cómo activarla otra vez. Son los pasos 4 y 5 de esta
página.

</details>

<details><summary><b>¿Cómo vuelvo a como estaba antes?</b></summary>

Abre `UNDO` en el PC y sigue las preguntas. Quita las tres apps, con su clave, notas y ajustes, y devuelve la pantalla y el asistente de antes. Tus otras
apps no cambian.

</details>

## Privacidad

- **Clave de IA:** se cifra en el PC para tu TV y se guarda solo en ella. En este repositorio no hay ninguna clave.
- **Pantalla de inicio:** no tiene acceso a internet. Para los temporizadores y los botones usa la Accesibilidad de la TV, que le muestra las teclas del
  control y qué app se abrió. Eso se queda en la TV.
- **Preguntas:** las que necesitan IA van a la empresa elegida, y cada una tiene sus reglas. En la cuota gratuita de Gemini, Google puede usar el contenido
  para mejorar sus productos, y puede haber personas que lo lean. No digas datos personales.
- **Búsquedas del asistente:** las palabras de la búsqueda van a Google Noticias y a Bing. En preguntas con «cerca de mí» o «mi ciudad», también va el nombre
  de la ciudad.
- **Voz:** el servicio de voz que viene con la TV convierte el habla en texto.
- **Agenda:** se lee solo en la TV y nunca se envía a la IA. Viene desactivada.
- **Tus fotos:** van de tu ordenador a tu TV y a ningún otro sitio. La TV guarda una copia de cada una en el tamaño de su pantalla, sin los datos de dónde
  y cuándo se tomó. Las otras apps de la TV no pueden leerlas.
- **Notas:** se quedan en la TV. Van a la empresa de IA si le haces a la IA una pregunta sobre ellas, o si dices un tiempo en la nota, como «en 10
  minutos», porque entonces es la IA la que pone el temporizador. Un «recuérdame» con un número, o dicho de una forma que la TV no conoce, también va a la IA.
- **Tiempo y marea:** la ciudad elegida va a Open-Meteo.
- **Feriados y moneda:** si activas esas líneas, las letras de tu país van a [Nager.Date](https://date.nager.at/) y las de su moneda a
  [AwesomeAPI](https://docs.awesomeapi.com.br/) o [Exchange Rate API](https://www.exchangerate-api.com). Los feriados de Brasil ya están en la app.
- **Encontrar tu ciudad:** solo cuando todavía no se eligió ninguna ciudad, o cuando lo pides, la TV consulta [GeoJS](https://www.geojs.io/), que deduce la
  ciudad por tu dirección de internet. Sin GPS y sin la dirección de tu casa.
- **Versiones nuevas:** una vez al día, la TV descarga de esta página, en GitHub, un archivo pequeño con los números de las últimas versiones. No se envía
  nada sobre ti. Se desactiva en la app **Agente**, en **Configuración → Avisar de versiones nuevas**.
- **Tu ciudad en las noticias y en el asistente:** su nombre va a Google Noticias si eliges el tema **Mi ciudad**, y a la empresa de IA junto con tus
  preguntas. Lo segundo se desactiva en la app **Agente**, en **Configuración → Usar mi ciudad**.

¿Encontraste un problema de seguridad? Mira [SECURITY.md](SECURITY.md) (en inglés).

## Límites

- Probado en un solo dispositivo, con Android 11. Para Android 8 y 13, Fire OS 7 y 8, Mac y Linux, el instalador solo se ensayó con un dispositivo simulado.
- Las traducciones las hizo una IA y no las revisaron hablantes de cada idioma. El instalador y esta guía existen en inglés, francés,
  portugués y español.
- La voz en cada idioma depende de las voces que tenga la TV.
- El instalador para Mac y Linux pasa los mismos ensayos que el de Windows, pero todavía no se usó con una TV de verdad.
- Las fotos de iPhone en formato HEIC aún no se han probado en una TV real, y necesitan Android 9 o posterior. JPG y PNG sirven en todas.
- Las ventanas a las ciudades son dibujos, no fotos, y muestran la hora de tu TV, no la de la ciudad.
- Solo aparecen los feriados de todo el país, no los de una región o ciudad. Algunos países, como India, no están en la lista usada.
- En otros modelos, los botones del control pueden comportarse de otra forma.
- Las preguntas del quiz las escribe una IA y pueden tener errores.
- La marea es una estimación. No la uses para navegar.
- Si la TV se reinicia o se queda sin corriente, «apagar en X minutos» se cancela: el reloj puede volver con la hora equivocada.
- La pantalla de inicio supera el límite de 640 KB del proyecto original.

### Fire TV

- El botón Inicio siempre abre la pantalla de Amazon. La nueva intenta aparecer justo después, mediante la Accesibilidad.
- Las opiniones sobre programas parecidos no coinciden. En algunos modelos puede que no funcione. En ese caso, abre **Inicio** desde la lista de apps.
- Una actualización de Amazon puede desactivar esto. Si pasa, abre `INSTALL` otra vez.
- El micrófono del control es de Alexa, y su botón no se puede cambiar. En la app **Agente**, elige **Escribir** y escribe.

## Para programadores

| Carpeta | Qué es |
|---|---|
| [`launcher/`](launcher/) | La pantalla de inicio, versión 4.9.0, modificada a partir de [Clean Your TV](https://github.com/Gathin23/cleanyourtv) |
| [`assistant/`](assistant/) | El asistente, versión 4.9.0 |
| [`weather/`](weather/) | Tiempo y marea, versión 1.7.0, modificada a partir del complemento Weather de Clean Your TV |
| [`apks/`](apks/) | Las tres apps ya compiladas, que usa el instalador |
| [`tools/`](tools/) | Lo que ejecutan los archivos `INSTALL`, `CHANGE-KEY` y `UNDO` |
| [`tests/`](tests/) | Los ensayos del instalador, con una TV simulada. GitHub los ejecuta en cada cambio |
| [`languages/`](languages/) | Las traducciones de las apps, un archivo por idioma |
| [`theme/`](theme/) | Los fondos de pantalla y la disposición que se ven en las fotos |

Los APK de `apks/` salen de este código. Para compilar los tuyos, con JDK 17 (`JAVA_HOME`) y Android SDK 34 (`ANDROID_HOME`):

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1
```

Compila las tres en el mismo PC: el temporizador y la agenda solo aceptan apps con la misma firma. Por la misma razón, si ya tienes las que vienen listas,
ejecuta `UNDO` antes de instalar las tuyas.

¿Quieres ayudar, aunque no programes? Mira [CONTRIBUTING.md](CONTRIBUTING.md) (en inglés).

## Créditos y licencia

Código bajo la [licencia MIT](LICENSE).

- Lanzador y fondos de pantalla (tema `scenes`): [Clean Your TV](https://github.com/Gathin23/cleanyourtv), de Gathin y colaboradores.
- El tiempo: el complemento Weather, de [@Sumyabazar1](https://github.com/Sumyabazar1). Datos: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
- Fuente Outfit: SIL Open Font License 1.1 ([texto](launcher/FONT-LICENSE-OFL.txt)).
- Iconos Fluent Emoji: [licencia](launcher/ICONS-LICENSE-FLUENT-EMOJI.txt).

Hecho con Claude Code. Netflix, YouTube, Gemini, NVIDIA, Fire TV y las demás marcas pertenecen a sus dueños. Este proyecto no está vinculado a ellas.
