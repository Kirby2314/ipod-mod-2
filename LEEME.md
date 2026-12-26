# iPod Spotify (Fabric, Minecraft 26.3)

Requiere Spotify Premium.

## Spotify (una vez)
1. Entra en developer.spotify.com/dashboard y crea una app (Web API).
2. Redirect URI, exacta: http://127.0.0.1:8888/callback
3. Copia el Client ID. No necesitas el Client Secret.

## Obtener el .jar sin instalar nada (GitHub)
1. Crea un repositorio y sube el CONTENIDO de esta carpeta.
2. Comprueba que existe .github/workflows/build.yml (las carpetas con punto a veces no se suben; créalo con "Add file > Create new file").
3. En la pestaña Actions, abre la ejecución y descarga el artefacto "ipod-spotify". Dentro está el .jar.

Alternativa: abre la carpeta en IntelliJ con JDK 25 y ejecuta la tarea build (queda en build/libs/).

## Instalar en Modrinth App
1. Crea una instancia de Minecraft 26.3 con Fabric (loader 0.19.5 o más nuevo).
2. Añade Fabric API desde el contenido de la instancia.
3. Añade el .jar como archivo local (o cópialo en la carpeta mods de la instancia).

## Usar
Receta: III / IGI / IRI (I = lingote de hierro, G = panel de cristal, R = redstone).
También está en el inventario creativo, pestaña de herramientas.
Abre Spotify en el PC o el celular, haz clic derecho con el iPod y conecta tu cuenta.

La sesión se guarda en config/ipod-spotify.json: no compartas ese archivo.
