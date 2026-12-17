# Aplicación Móvil para Android de Registro Personal de Historial Médico

Aplicación móvil diseñada para el registro, organización y seguimiento de la información de salud personal y de personas a cargo (hijos o adultos mayores) de manera centralizada y privada.

## Stack Tecnológico

- **Kotlin** + **Jetpack Compose** (interfaz de usuario)
- **Room** - persistencia local (base de datos SQLite en el dispositivo)
- **SQLCipher** + **Android Keystore** - cifrado de la base de datos
- **BiometricPrompt** + **EncryptedSharedPreferences** - autenticación y seguridad local
- **ML Kit Document Scanner** - escaneo y adjunto de documentos (recetas medicas y examenes)
- **ML Kit Text Recognition** - lectura en el dispositivo del texto de recetas, cajas de medicamentos y papeles con la presión arterial
- **AlarmManager** + **BroadcastReceiver** - recordatorios diarios de medicamentos y notificaciones previas a horas medicas
- **PdfDocument** (API nativa de Android, sin librerias externas) - generacion y exportacion del historial medico en PDF
- **JUnit**, **Compose UI Test** y **Espresso** - pruebas unitarias e instrumentadas

## Arquitectura y Privacidad

Esta aplicación almacena toda la información de forma local en el dispositivo, sin backend ni servidor externo. La decisión considera que la Ley N° 19.628, modificada por la Ley N° 21.719, clasifica los datos de salud como datos sensibles: mantenerlos en el dispositivo evita transmitirlos o almacenarlos en servidores externos. Esto no constituye una declaración de cumplimiento normativo. Las librerías de ML Kit agregan el permiso de internet al manifiesto y envían a Google datos técnicos de uso, sin las fotos ni el texto leído. El escaneo y la lectura de texto se hacen en el dispositivo, y la aplicación no envía datos de salud a ningún servidor. Al crear el perfil y desde la lista de pacientes se puede leer el aviso de privacidad, que explica esto en palabras simples.

Seguridad actual: la base de datos está cifrada con SQLCipher. Su clave es aleatoria, se crea la primera vez que se abre la base y se guarda cifrada con una clave de Android Keystore. Si al actualizar se encuentra una base sin cifrar de una versión anterior, se cifra sola conservando los datos. Los respaldos también se cifran con SQLCipher, con una contraseña propia de al menos 8 caracteres que no se guarda en el teléfono. El PIN se guarda con PBKDF2 y sal dentro de EncryptedSharedPreferences, con límite de intentos, y la app vuelve a pedir el acceso tras 30 segundos fuera. Los datos quedan excluidos del respaldo en la nube y de la transferencia a otro dispositivo, por lo que no se pueden recuperar si se pierde el teléfono.

El codigo esta organizado por paquetes segun responsabilidad:
- `ui/auth` - pantallas de bloqueo, creación e ingreso del PIN, y la información de emergencia que se abre sin PIN.
- `ui/perfil` - pantalla inicial para crear el perfil del titular.
- `ui/historial` - lista de pacientes y pantalla del paciente con barra inferior (Hoy, Historial, Ficha y Compartir). Cada sección (medicamentos, horas médicas, exámenes y presión arterial) tiene su lista, su detalle y su formulario en archivos separados, y comparten componentes en `ComponentesHistorial.kt`. La ficha y el formulario del paciente están en `FichaPaciente.kt` y `PacienteFormulario.kt`.
- `ui/components` - selectores reutilizables de fecha, hora y opciones, aviso de ajustes para los recordatorios y aviso de privacidad.
- `data` - entidades y DAOs de Room, paso de la base sin cifrar a cifrada, y reglas del paciente, de los datos de emergencia, de los exámenes, del recuento de pastillas y de la presión arterial.
- `security` - biometría, manejo del PIN cifrado, hash y límite de intentos del PIN, reglas de bloqueo y clave de la base de datos.
- `alarms` - programación de recordatorios, receivers de notificaciones y revisión de los permisos que necesitan.
- `export` - generación del PDF del historial.
- `util` - utilidades de formato y conversión de fechas, orden alfabético en español, reglas de texto compartidas por los formularios, guardado de los documentos escaneados y lectura de texto con ML Kit.

## Modelo de datos

La base de datos está en la versión 13. Un **Perfil** representa al titular del dispositivo y agrupa a sus **Pacientes** (el propio titular y/o personas a su cargo). Cada paciente guarda su ficha (fecha de nacimiento, sexo, estado civil, previsión y grupo sanguíneo), sus datos para emergencias (alergias, enfermedades y un contacto con teléfono) y si esos datos se muestran sin PIN.
De cada paciente dependen sus **Medicamentos**, **Horas Médicas**, **Exámenes**, registros de **Presión Arterial** y **Vacunas**. Los recordatorios se guardan en la tabla **Alarma** (varias por medicamento, o una por hora médica o por vacuna), las tomas en **ControlToma** y el resumen de cada día (tomas que tocaban y tomas marcadas) en **TomasDelDia**. Un medicamento con recordatorios puede guardar cuántas pastillas quedan y cuántas se toman en cada toma.

Desde la versión 7 el esquema se exporta en `app/schemas` y los cambios de estructura se hacen con migraciones. La versión 8 agrega el conteo de pastillas, la 9 los datos de emergencia del paciente, la 10 las pastillas descontadas en cada toma, la 11 la fecha de suspensión de un medicamento, la 12 las vacunas con el recordatorio de su próxima dosis y la 13 la asistencia a las horas médicas y el resumen de tomas de cada día, todas con migraciones automáticas de Room que conservan los datos existentes. El borrado destructivo queda limitado a las versiones anteriores a la 7.

## Estrategia de Ramas (GitFlow)

Este proyecto sigue el modelo GitFlow:

- **main** - código estable
- **develop** - rama de integración, unión de módulos terminados
- **feature/autenticacion** - módulo de seguridad (biometría y PIN)
- **feature/historial-medico** - módulo de registro de historial médico
- **feature/alarmas-recordatorios** - módulo de notificaciones
- **feature/exportacion** - módulo de exportacion/compartición de datos
- **feature/room-v7** - rediseño de la base de datos (pacientes, alarmas y nuevas tablas)
- **feature/presion-arterial** - registro de presión arterial
- **feature/recordatorios-horas-medicas** - anticipacion del recordatorio y reprogramacion de alarmas
- **feature/control-tomas** - control diario de tomas de medicamentos
- **feature/pruebas-e2e** - pruebas de extremo a extremo del flujo de exportacion a PDF
- **feature/pruebas-unitarias** - pruebas unitarias de fechas, alarmas y regla del PIN
- **feature/pruebas-integracion** - pruebas de integración de la base de datos y del PIN
- **feature/prueba-e2e-presion** - pruebas de extremo a extremo del registro de presión arterial
- **feature/validacion-entradas** - validación de los campos de texto (largo máximo, caracteres permitidos y espacios) y sus pruebas
- **feature/solicitudes-examenes** - estado próximo o realizado de los exámenes y consulta en que se pidió cada uno
- **fix/documentos-escaneados** - guardado de los documentos escaneados fuera de la caché y su borrado junto con el registro
- **feature/recuento-pastillas** - conteo de pastillas, aviso cuando quedan pocas y reposición
- **feature/reconocimiento-texto** - lectura de recetas, cajas y presión arterial con reconocimiento de texto
- **fix/recordatorios-samsung** - alarmas exactas con la exención de batería, aviso de ajustes y reprogramacion sin perder recordatorios pendientes
- **fix/seguridad** - limite de intentos y hash con sal del PIN, nuevo bloqueo al volver a la app, sin respaldo de datos y menos datos de salud visibles fuera de la app
- **fix/pdf** - texto largo partido entre páginas, imágenes reducidas para no agotar la memoria, aviso de documento no disponible y fecha de generación
- **feature/diseno-simple** - diseño simplificado con barra inferior Hoy, Historial y Compartir, listas con detalle, formularios en pantalla aparte y tema propio
- **feature/pruebas-avance** - pruebas de integración y de extremo a extremo del control de tomas, de los exámenes y del PIN incorrecto
- **feature/ficha-paciente** - ficha del paciente, lista de pacientes rediseñada y datos de la ficha en el PDF
- **feature/editar-registros** - edición de medicamentos, horas médicas, exámenes y presiones ya guardados
- **feature/docker** - compilación del APK con Docker
- **feature/ajustes-usabilidad** - signo + en nombre y dosis, ingreso sin huella, aviso de recordatorios en Hoy y aviso de privacidad
- **feature/rediseno** - rediseño de las pantallas de acceso
- **feature/bd-cifrada** - cifrado de la base de datos con SQLCipher y paso de la base existente a cifrada
- **feature/acceso-emergencia** - información de emergencia sin PIN, opcional por paciente
- **feature/emergencia-yo-primero** - el dueño del teléfono aparece primero en la información de emergencia
- **feature/icono-app** - icono propio de la aplicación
- **feature/rediseno-pacientes** - avatar con la inicial, fecha en Hoy y botones de alto mínimo 56
- **feature/pdf-emergencia** - alergias, enfermedades y contacto de emergencia en el PDF
- **fix/pastillas-fantasma** - desmarcar una toma devuelve solo las pastillas que se descontaron
- **fix/notificaciones-tomas** - sin recordatorio si la toma ya está marcada y notificación que se quita al marcarla
- **fix/modo-oscuro** - sin volver al bloqueo al cambiar el tema y fondo oscuro desde que se abre la app
- **fix/orden-alfabetico** - orden por nombre en español, con tildes, minúsculas y la ñ
- **fix/pastillas-repetido** - texto de las pastillas sin repetir el título en el detalle del medicamento
- **feature/avisar-cambios** - aviso antes de salir de un formulario con cambios sin guardar
- **fix/documentos-huerfanos** - borrado de los escaneos que no pertenecen a ningún registro
- **feature/suspender-medicamento** - suspender y reanudar un medicamento sin borrarlo
- **feature/cambiar-pin** - cambio del PIN pidiendo el actual, con el mismo límite de intentos del bloqueo
- **feature/borrar-datos** - borrado de todos los datos de la aplicación con PIN y confirmación
- **feature/estilo-amable** - estilo con fuente Nunito, un color por sección, resumen de tomas en Hoy y modo oscuro propio
- **feature/vacunas** - registro de vacunas por paciente con recordatorio de la próxima dosis
- **feature/registro-cumplimiento** - asistencia a las horas médicas y resumen diario de tomas para el calendario
- **feature/grafico-presion** - gráfico de las últimas mediciones de presión
- **feature/calendario** - pestaña Calendario con el cumplimiento de cada día
- **feature/respaldo-cifrado** - respaldo cifrado con contraseña para pasar los datos a otro teléfono
- **feature/estilo-resto** - estilo de colores por sección en las pantallas de acceso, emergencia, Su cuenta y los avisos
- **feature/tomada-notificacion** - botón "Marcar como tomada" en la notificación del medicamento

## Como Correr el Proyecto

1. Clonar el repositorio
2. Usar la rama 'main' (version estable) o 'develop' (version en desarrollo)
3. Abrir el proyecto en Android studio
4. Sincronizar Gradle (opcion: Sync Now)
5. Ejecutar en emulador o dispositivo físico con Android 7.0 (API 24) o superior

También se puede compilar el APK con Docker, sin Android Studio (la imagen base pesa unos 21 GB):

```
docker compose build
docker compose up
```

El APK queda en la carpeta `salida/`. Su firma de depuración es distinta a la de Android Studio, por lo que no se instala encima de una versión instalada desde Android Studio.

## Estado Actual

- **Autenticación:** biometría y PIN de respaldo funcionando. Desde la lista de pacientes, "Cambiar PIN" pide el PIN actual y el nuevo dos veces. Los intentos fallidos cuentan igual que en el bloqueo, así que esa pantalla no sirve para adivinar el PIN. La huella no cambia. "Borrar todos los datos" pide el PIN y una última confirmación, cancela los recordatorios y borra pacientes, historial, documentos escaneados, archivos temporales y el PIN. La aplicación vuelve a pedir crear un PIN, como recién instalada. El PIN se borra al final: si la aplicación se cierra a mitad del borrado, nunca quedan datos sin PIN.
- **Perfil y pacientes:** en el primer inicio se crea el perfil del titular, con la opción de registrarse también como paciente. La lista de pacientes muestra la inicial, la relación, la edad y un aviso si falta completar la ficha. Cada paciente tiene una pestaña **Ficha** con sus datos personales, de salud y de contacto de emergencia, desde donde se editan o se elimina al paciente. Al guardar, la ficha exige todos los datos personales, y el grupo sanguíneo admite "No lo sabe" para no inventar un dato peligroso. La relación se elige de una lista, solo puede haber un paciente registrado como "Yo" y no se puede repetir un paciente con el mismo nombre y relación. Las reglas están en `data/ReglasPaciente.kt`.
- **Diseño y navegación:** la pantalla de cada paciente abre en **Hoy**, con la fecha y cuántas tomas quedan en el día, las tomas pendientes (con aviso cuando quedan pocas pastillas), la próxima hora médica, el próximo examen agendado y la próxima dosis de una vacuna. **Historial** muestra cinco tarjetas (medicamentos, horas médicas, exámenes, presión arterial y vacunas) con un resumen de cada una. Al tocar una se abre su lista, y cada registro se abre con "Ver detalle". Los formularios se muestran en una pantalla aparte y conservan lo escrito al cambiar de pestaña. Si se intenta salir de un formulario con cambios sin guardar, la aplicación pregunta antes de descartarlos. Eliminar solo está dentro del detalle y pide confirmación. **Calendario** muestra el mes con el cumplimiento de cada día. **Compartir** genera el PDF. El estilo usa la fuente Nunito, tonos verde azulado y un color por sección, con modo claro y oscuro según el ajuste del teléfono.
- **Historial médico:** registro, edición y eliminación de medicamentos, horas médicas, exámenes y presiones por paciente. Al editar una hora médica, el recordatorio solo se vuelve a programar si cambia la fecha o la anticipación; al editar un medicamento, solo cambian las alarmas de las horas agregadas o quitadas. Medicamentos y exámenes permiten escanear y adjuntar documentos con ML Kit Document Scanner. Los documentos escaneados se copian al almacenamiento interno de la aplicación, para que no se pierdan si se borra el caché, y se eliminan junto con el medicamento, examen o paciente al que pertenecen. Al abrir la aplicación se borran los escaneos de más de una hora que no pertenecen a ningún registro, por ejemplo los de un formulario que se cerró sin guardar. Las fechas y horas se eligen con calendario y reloj.
- **Suspender medicamentos:** un medicamento que se dejó de tomar se puede suspender desde su detalle en vez de eliminarlo. Sus recordatorios dejan de sonar, también al reiniciar el teléfono, y no aparece en Hoy ni en la información de emergencia. La lista lo muestra al final, bajo "Suspendidos", con la fecha desde que está suspendido, y el PDF lo incluye con esa fecha. Al reanudarlo, sus recordatorios se vuelven a programar. Si se intenta agregar otro con el mismo nombre, la aplicación indica que está suspendido y que se puede reanudar.
- **Solicitudes de exámenes:** al registrar un examen se indica si es próximo o ya fue realizado. Un examen próximo puede quedar sin fecha (solicitado) o con una fecha que no sea pasada (agendado); uno realizado exige una fecha que no sea futura y admite un resultado opcional. Un examen próximo se puede marcar como realizado desde su detalle. Opcionalmente se indica la consulta en que se pidió, elegida entre las horas medicas ya ocurridas del paciente; la fecha del examen no puede ser anterior a esa consulta, y la consulta se muestra en el detalle y en el PDF. Las reglas estan en `data/ReglasExamen.kt`.
- **Presión arterial:** registro de mediciones por paciente (sistólica, diastólica, pulso opcional, fecha y hora), con validación de rangos. Con dos o más mediciones, la lista empieza con un gráfico de líneas de las últimas 15 (sistólica en azul y diastólica en naranja, colores que se distinguen también con daltonismo); al tocar o deslizar el dedo muestra los valores y la fecha de cada medición. El gráfico no marca zonas ni límites: la aplicación registra y muestra valores, no los interpreta.
- **Asistencia a horas médicas:** una hora médica que ya pasó se puede marcar como "Asistió" o "No asistió" desde su detalle, y Hoy pregunta "¿Fue a esta consulta?" por la última de la semana sin respuesta, desde una hora después de su inicio. Si al editarla la consulta queda en el futuro, la respuesta se borra. La lista muestra la respuesta en las anteriores y el PDF la incluye cuando existe. Las reglas están en `data/ReglasAsistencia.kt`.
- **Calendario de cumplimiento:** la pestaña Calendario muestra un mes con un cuadro por día, más oscuro mientras más tomas se marcaron: todas, la mitad o más, menos de la mitad, ninguna (borde rojo) o sin datos (gris). El día de hoy no se marca como incompleto hasta que termina. Cada cuadro lleva un punto por consulta, examen o vacuna de ese día, con el color de su sección. Al tocar un día se ve cuántas tomas se marcaron y cada consulta (asistió, no asistió, sin responder o próxima), examen (con su estado) y vacuna (puesta o próxima dosis). Debajo del mes se resumen las tomas marcadas y los días con todas sus tomas, sin contar el día en curso. Los colores tienen contraste suficiente en modo claro y oscuro, y el lector de pantalla lee cada día completo. Las reglas están en `data/ReglasCalendario.kt`.
- **Respaldo cifrado:** desde "Respaldo de datos" en la lista de pacientes se crea una copia de todos los datos y los documentos escaneados, cifrada con una contraseña propia (mínimo 8 caracteres, distinta del PIN). El archivo se guarda donde la persona elija, solo con la fecha en el nombre. Para restaurarlo se elige el archivo y se escribe su contraseña; después de una confirmación, los datos del teléfono se reemplazan por los del respaldo en una sola transacción, así que si algo falla quedan los de antes. Las alarmas anteriores se cancelan y se programan las del respaldo. Un respaldo de una versión anterior de la aplicación se actualiza al restaurarlo, y uno de una versión más nueva se rechaza. El archivo es una base SQLCipher: la clave sale de la contraseña y las fotos van dentro, divididas en partes. La lógica está en `data/Respaldo.kt` y las reglas de la contraseña en `data/ReglasRespaldo.kt`.
- **Vacunas:** registro de las vacunas ya puestas de cada paciente: nombre, dosis (primera, segunda, tercera, refuerzo, única, anual o "No lo sabe"), fecha de vacunación que no puede ser futura, lugar opcional y fecha de la próxima dosis, que debe ser posterior a la vacunación. No se puede registrar dos veces la misma vacuna en la misma fecha. La próxima dosis puede tener un recordatorio a las 9:00 del mismo día, 1 día antes o 1 semana antes. Hoy y la tarjeta del historial muestran la próxima dosis pendiente, que deja de mostrarse al registrar una dosis posterior de la misma vacuna. Las reglas están en `data/ReglasVacuna.kt`.
- **Reconocimiento de texto:** al escanear una receta o la caja de un medicamento, la aplicación propone el nombre y la dosis, y en la caja también las pastillas, solo en los campos vacíos. La presión arterial se lee desde un papel, en números o palabras ("120/80" o "ciento veinte sobre ochenta") o con etiquetas en la misma línea. El texto se procesa en el dispositivo y el usuario revisa los valores antes de guardar. La receta queda adjunta; las fotos de la caja y de la presión no se guardan. No reconoce de forma confiable la letra manuscrita y, en las pruebas con un tensiómetro, no leyó correctamente su pantalla de 7 segmentos, por lo que esos valores se ingresan a mano. Las reglas están en `util/ReglasOcr.kt`.
- **Control de tomas:** la pestaña Hoy muestra cada toma del día de los medicamentos con recordatorio, primero las pendientes y en orden de hora, con el botón "Marcar como tomada". Una toma marcada queda como "Tomada" y se puede desmarcar si fue un error. Si la toma ya está marcada cuando llega su hora, no se envía el recordatorio de ese día, y al marcarla se quita la notificación que ya había llegado. La notificación de un medicamento trae el botón "Marcar como tomada", que marca la toma del día al que pertenece sin abrir la aplicación y descuenta las pastillas igual que en Hoy. No marca nada si después se quitó esa hora o se suspendió el medicamento, y en la pantalla de bloqueo pide desbloquear el teléfono antes (Android 12 o superior). Las marcas se guardan por día: al cambiar el día, las tomas vuelven a quedar pendientes. Cada día se guarda cuántas tomas tocaban y cuántas se marcaron (al abrir la aplicación, al sonar un recordatorio y al marcar), para el calendario; los días anteriores a la versión 13 no tienen ese dato.
- **Recuento de pastillas:** al agregar un medicamento con recordatorios se puede indicar cuántas pastillas quedan y cuántas se toman en cada toma. Marcar una toma descuenta esas pastillas, o las que queden si son menos, y desmarcarla devuelve solo las que descontó. Tocar el botón varias veces seguidas no descuenta de más. La tarjeta y el detalle del medicamento muestran para cuántos días alcanzan y avisan "Reponga pronto" cuando alcanzan para 5 días o menos, y el mismo aviso se agrega a la notificación del recordatorio. En el detalle, el botón Reponer suma las pastillas compradas ("Contar pastillas" si el medicamento no llevaba la cuenta). Las reglas están en `data/ReglasPastillas.kt`.
- **Alarmas y recordatorios:** varios recordatorios diarios por medicamento, un recordatorio por hora médica, eligiendo con cuánta anticipación avisar (30 minutos, 1 hora, 2 horas o 1 día), y uno por la próxima dosis de una vacuna. Con la exención del ahorro de batería, los recordatorios se programan con alarmas exactas. Sin ella son aproximados: Android puede retrasarlos hasta una hora y, en algunos fabricantes como Samsung, pueden quedar retenidos hasta abrir la aplicación. Si hay recordatorios activos y falta la exención o el permiso de notificaciones, la lista de pacientes muestra un aviso que lleva a cada ajuste. Al abrir la aplicación solo se programan las alarmas que faltan, para no perder un recordatorio pendiente; al reiniciar el dispositivo o actualizar la aplicación se reprograman todas.
- **Validación de entradas:** los campos de texto libre (nombres, relación, medicamento, dosis, especialidad, lugar, tipo y resultado de examen, nombre de la vacuna) quitan los espacios sobrantes, tienen un largo máximo con contador y aceptan solo los caracteres que corresponden a cada campo (por ejemplo, el nombre de una persona solo admite letras, espacios, apostrofo y guion). Las reglas están en `util/ReglasTexto.kt` y las usan todos los formularios.
- **Acceso de emergencia:** desde la ficha se puede activar, por paciente, que sus datos básicos se muestren sin PIN. Viene apagado y pide confirmación al activarlo. Con al menos un paciente activado, la pantalla de bloqueo muestra una tarjeta que abre la información de emergencia: nombre, edad, grupo sanguíneo, previsión, alergias, enfermedades, medicamentos y el contacto, con un botón que abre el marcador sin llamar. El dueño del teléfono aparece primero. No se muestran exámenes, horas médicas, presión, vacunas ni documentos. Solo se puede abrir con el teléfono desbloqueado; con el teléfono bloqueado está la información de emergencia del propio Android. Las reglas están en `data/ReglasEmergencia.kt`.
- **Exportación:** desde la pestaña Compartir, el botón "Compartir historial en PDF" genera un PDF con la ficha del paciente (datos personales, grupo sanguíneo, alergias, enfermedades y contacto de emergencia) y su historial completo (medicamentos, horas médicas, exámenes, presión arterial y vacunas, incluidas las imágenes escaneadas) y lo comparte mediante el selector de apps del sistema. El PDF indica la fecha en que se generó, parte el texto largo entre páginas, reduce las imágenes para no agotar la memoria y muestra "(Documento no disponible)" si falta un archivo. El PDF temporal se borra al generar otro y al volver a abrir la aplicación.
- **CI/CD:** GitHub Actions compila el proyecto y ejecuta las pruebas unitarias en cada push.
- **Pruebas:**
  - 157 casos unitarios (conversión de fechas, día de la toma de un recordatorio atrasado, orden alfabético en español, reglas de las alarmas, reglas de las vacunas y su recordatorio, cuándo preguntar por la asistencia a una consulta, cuándo se puede marcar una toma desde la notificación, estado de cada día del calendario, semanas del mes y resumen de tomas, contraseña y nombre del archivo del respaldo, reglas del PIN, tiempo de bloqueo, intentos y hash del PIN, reglas del estado y la fecha de los exámenes, reglas de recuento de pastillas, escaneos sin registro que se pueden borrar, edad y datos del paciente, datos de emergencia, lectura de medicamentos y presión desde el texto escaneado, y reglas de texto con entradas inválidas: vacías, solo espacios, demasiado largas, con números, emojis o símbolos), que el CI ejecuta en cada push.
  - 35 casos de integración sobre la base de datos (creación del perfil, medicamentos con alarmas, un medicamento suspendido y reanudado que apaga y vuelve a activar sus alarmas, editar uno suspendido sin reanudarlo, borrado en cascada de un paciente, una toma marcada dos veces que descuenta una sola pastilla, tomas desmarcadas que devuelven solo las pastillas descontadas, un examen que se conserva al borrar su hora médica, una vacuna y su recordatorio que se borran con el paciente, cambiar el recordatorio de una vacuna, el resumen de tomas del día contado igual que Hoy y los pacientes que se muestran en emergencia), sobre el respaldo (crearlo y restaurarlo en otra base cifrada con una receta escaneada de más de 1 MB, y que otra contraseña no lo abra), sobre el cifrado (clave de la base y paso de una base sin cifrar a cifrada) y sobre el PIN cifrado (incluido cambiarlo con el PIN actual y que un PIN actual incorrecto no lo cambie y cuente el intento) y sobre borrar todos los datos sin que quede ningún registro, documento ni el PIN.
  - 5 pruebas de extremo a extremo que entran con PIN: exportar el PDF de un paciente, registrar una presión arterial, rechazar un PIN incorrecto, marcar una toma en Hoy que descuenta una pastilla y activar la información de emergencia para verla desde el bloqueo.
  - Las de integración y extremo a extremo se ejecutan desde Android Studio en un emulador; el CI no las ejecuta.
  - Las de extremo a extremo borran los datos de la aplicacion en el dispositivo donde se ejecutan.

## En Desarrollo y Pendiente
- Sin pendientes por ahora

## Licencia

Este proyecto usa licencia MIT, ver archivo [LICENSE](LICENSE)
