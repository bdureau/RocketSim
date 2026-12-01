# -*- coding: utf-8 -*-
S = [
'Simulador de vuelo con control activo para cohetes amateur (TVC y timones móviles)',  # 0
'MANUAL DE USUARIO',
'Versión del software 1.0.0 – Edición del manual: diciembre de 2026',
'Windows · macOS · Linux',
'Índice',
'1. Introducción',  # 5
'2. Instalación y puesta en marcha',
'3. La interfaz de un vistazo',
'4. Inicio rápido',
'5. Importar el cohete',
'6. Elegir el motor',  # 10
'7. Configurar los actuadores',
'8. Entorno y simulación',
'9. Auto-ajuste y criterios de estabilidad',
'10. Calcular las ganancias (pestaña Ganancias)',
'11. Simular y visualizar el vuelo (pestaña Vuelo 3D)',  # 15
'12. Analizar la telemetría',
'13. Informe',
'14. Exportar al ordenador de vuelo',
'15. Línea de comandos',
'16. Ejemplos comentados',  # 20
'17. Solución de problemas',
'18. Limitaciones y seguridad',
'19. Glosario',
'La interfaz está disponible en español, inglés, francés, alemán e italiano (véase la sección 2.5). Las capturas de este manual muestran la interfaz en español y los textos de pantalla se citan exactamente como aparecen, por ejemplo ⟦ui.btn.tune⟧.',
'Nota',  # 25
'Importante',
'Consejo',
'RocketSim 6-DOF le ayuda a diseñar la estabilización activa de un cohete amateur aerodinámicamente inestable, normalmente un cohete sin aletas o con aletas reducidas que vuela con un motor de larga combustión. Responde a tres preguntas prácticas:',
'**¿Qué ganancias debe usar mi ordenador de vuelo?** El programa calcula ganancias PID (Kp, Ki, Kd) que cambian durante el vuelo (programación de ganancias) para un motor con cardán (TVC) y/o timones móviles.',
'**¿Volará recto el cohete, y hasta cuándo?** Una simulación completa de seis grados de libertad muestra el vuelo en 3D y determina el instante y la altitud exactos en que se pierde el control (normalmente justo después del fin de combustión si el cohete no tiene aletas).',  # 30
'**¿Qué apogeo puedo esperar?** Se indican el apogeo, la velocidad máxima, el número de Mach, la presión dinámica y el uso de los actuadores.',
'1.1 Flujo de trabajo típico',
'Importar el cohete desde OpenRocket (.ork) o RockSim (.rkt).',
'Elegir un motor de larga combustión (lista integrada, archivo .eng/.rse o thrustcurve.org).',
'Describir su hardware: cardán o timones, deflexión máxima, velocidad y latencia de los servos.',  # 35
'Calcular las ganancias y después simular el vuelo.',
'Revisar la reproducción 3D, la telemetría y el informe; ajustar y repetir.',
'Exportar la tabla de ganancias al firmware de su ordenador de vuelo (.h para Arduino/Teensy/ESP32, o .json).',
'1.2 Conceptos clave en un minuto',
'Concepto',  # 40
'Qué significa para usted',
'CG / CP',
'Centro de gravedad / centro de presión (donde actúan las fuerzas aerodinámicas). Si el CP está delante del CG, el cohete es inestable y se da la vuelta sin control activo.',
'Margen estático',
'(CP − CG) dividido por el diámetro del cuerpo, en calibres. Positivo = estable por naturaleza, negativo = inestable.',  # 45
'Thrust Vector Control: el motor va montado en un cardán y lo orientan unos servos. Solo actúa mientras el motor está encendido.',
'Timones móviles / canards',
'Aletas orientadas por servos. Solo son eficaces si el cohete va lo bastante rápido (el efecto crece con la velocidad²); también controlan el alabeo.',
'Programación de ganancias',
'El empuje, la masa, la inercia y la velocidad cambian mucho durante el vuelo, por lo que las ganancias se dan como una tabla en función del tiempo (o de la velocidad).',  # 50
'Latencia',
'Retardo entre la medida y el movimiento del servo (10–30 ms habitualmente). Es el principal límite a la agresividad del regulador.',
'2.1 Windows – ejecutable listo para usar',
'Si ha recibido una versión empaquetada, no hay que instalar nada más: Java y JavaFX van incluidos.',
'**Carpeta portátil**: descomprima `RocketSim` y haga doble clic en `RocketSim.exe`. La carpeta puede copiarse en una memoria USB.',  # 55
'**Instalador**: ejecute `RocketSim-1.0.0.exe` y elija la carpeta; se crean una entrada en el menú Inicio y un acceso directo en el escritorio.',
'`RocketSim-CLI.exe` (misma carpeta) es la versión de línea de comandos (véase la sección 15).',
'2.2 Construir el ejecutable usted mismo',
'Desde la carpeta del proyecto, en Windows con un JDK 17 o posterior:',
'En lugar de JAVAFX_JMODS puede tener Maven en el PATH. En macOS/Linux, o para ejecutar desde las fuentes: `mvn -pl rocket-desktop javafx:run`, o `JAVAFX_LIB=/ruta/javafx-sdk/lib ./build.sh` y después `build/run-desktop.sh`.',  # 60
'Use jmods de JavaFX cuya versión corresponda a su JDK. El proyecto está pensado para JavaFX 21 LTS con JDK 17/21. Un JavaFX más reciente (p. ej. 27) requiere un JDK más reciente y hay que subir la opción `--release` en consecuencia.',
'2.3 Requisitos del sistema',
'Elemento',
'Mínimo',
'Recomendado',  # 65
'Sistema operativo',
'Memoria',
'Gráficos',
'OpenGL 2 / Direct3D 9 para la vista 3D',
'Cualquier GPU reciente',  # 70
'Pantalla',
'Internet',
'No necesario',
'Solo para descargas de thrustcurve.org',
'2.4 Primer arranque',  # 75
'Al arrancar se carga automáticamente un cohete de demostración: Ø 54 mm sin aletas, 0,6 m de largo, unos 600 g, con un motor AeroTech F10 de larga combustión. Es deliberadamente inestable (margen estático −3,9 calibres) para que pueda probar todas las funciones enseguida.',
'2.5 Idioma de la interfaz',
'Figura',
'Selector de idioma en la parte superior del panel de configuración',
'En el primer arranque RocketSim usa el idioma de su ordenador (español, inglés, francés, alemán o italiano; inglés para cualquier otro idioma). Para cambiarlo, abra la lista ⟦ui.language⟧ en la parte superior del panel de configuración y elija un idioma, o ⟦ui.lang.auto⟧ para volver a seguir el idioma del sistema.',  # 80
'El cambio es inmediato: se conservan todos los ajustes, y las ganancias y los resultados ya calculados se recalculan en el nuevo idioma (informe, avisos, nombres de eventos).',
'La elección se recuerda para el próximo arranque. El selector no está disponible mientras hay un cálculo en curso.',
'Los separadores decimales siguen el idioma (0.57 en inglés, 0,57 en español, francés, alemán e italiano). Los campos de entrada aceptan «.» y «,». Los archivos exportados (.h, .json, .csv) usan siempre «.».',
'En línea de comandos: añada `--lang en|fr|es|de|it`.',
'Ventana principal (pestaña Vuelo 3D durante la fase propulsada)',  # 85
'Zona',
'Función',
'Panel de configuración',
'Cinco secciones plegables: cohete, motor, actuadores, entorno, auto-ajuste. Desplácese para acceder a todos los campos.',
'Pestañas',  # 90
'⟦ui.tab.3d⟧, ⟦ui.tab.telemetry⟧, ⟦ui.tab.gains⟧, ⟦ui.tab.report⟧.',
'Vista 3D',
'El cohete orientado según la simulación, con cardán y timones animados. Arrastre para girar y use la rueda del ratón para el zoom.',
'Tiempo, fase de vuelo, altitud, velocidad vertical, Mach, inclinación, ángulo de ataque, alabeo, ángulos del cardán, empuje, margen estático y ganancias actuales.',
'Panel de detalle',  # 95
'Todos los valores instantáneos del instante mostrado.',
'Leyenda de vectores',
'Rojo = empuje, azul = sustentación aerodinámica en el CP, verde = velocidad del aire.',
'Barra de reproducción',
'Reproducir/pausa, velocidad, cursor de tiempo, salto al fin de combustión / a la inestabilidad. Controla a la vez la vista 3D y todos los gráficos.',  # 100
'Botones de acción',
'⟦ui.btn.tune⟧, ⟦ui.btn.simulate⟧, detener y exportar.',
'Barra de estado',
'Barra de progreso y resultado de la última acción (p. ej. instante de inestabilidad y apogeo).',
'Selector de idioma',  # 105
'Idioma de la interfaz (véase la sección 2.5).',
'4. Inicio rápido (5 minutos)',
'Inicie RocketSim: el cohete de demostración y el motor F10 ya están cargados.',
'Mantenga el modo ⟦mode.TVC⟧ en la sección 3.',
'Haga clic en ⟦ui.btn.tune⟧. Tras un segundo aproximadamente se rellena la pestaña ⟦ui.tab.gains⟧.',  # 110
'Haga clic en ⟦ui.btn.simulate⟧. El vuelo se calcula (5–15 s) y la barra de estado muestra el resultado, por ejemplo «Pérdida de estabilidad en t = 7,970 s (z = 287,3 m) — apogeo 359,3 m».',
'Pulse ▶ en la barra de reproducción para volver a ver el vuelo en 3D, o haga clic en ⟦ui.btn.toBurnout⟧ / ⟦ui.btn.toInstab⟧ para saltar a los momentos clave.',
'Abra ⟦ui.tab.telemetry⟧ para analizar las curvas y después exporte las ganancias con ⟦ui.btn.exportH⟧.',
'Cada vez que cambie un parámetro, pulse Intro o salga del campo: el resumen del cohete se actualiza de inmediato. Las ganancias y la simulación se recalculan la próxima vez que pulse los botones.',
'Secciones 1 (cohete) y 2 (motor)',  # 115
'En la sección ⟦ui.sec.rocket⟧:',
'⟦ui.cfg.importRocket⟧ abre un archivo OpenRocket (.ork) o RockSim (.rkt). Se leen ojiva, tubos, transiciones, aletas (trapezoidales, elípticas, libres), tubos interiores y soporte del motor, anillos, mamparos, masas, paracaídas, cordones elásticos y guías de lanzamiento, con las densidades de los materiales y las masas/CG impuestos.',
'⟦ui.cfg.demo⟧ vuelve a cargar el cohete de demostración.',
'Si el archivo .ork declara un motor (p. ej. AeroTech F10), se selecciona automáticamente si está disponible.',
'5.1 Leer el resumen del cohete',  # 120
'Línea',
'Significado',
'Longitud total y diámetro de referencia (máximo).',
'Masa a → b',
'Masa al despegue → masa tras la combustión (propulsante consumido).',  # 125
'CG a → b, CP',
'Centro de gravedad al despegue y al fin de combustión, y centro de presión (mm desde la punta de la ojiva).',
'Margen estático en calibres. «⚠ INESTABLE» significa que el CP está delante del CG.',
'Momentos de inercia de cabeceo/guiñada y de alabeo: determinan la rapidez de reacción del cohete.',
'Brazo de palanca TVC',  # 130
'Distancia del pivote del cardán al CG: cuanto más largo, más autoridad de control.',
'Compare masa, CG y CP con los valores de OpenRocket o RockSim. Una diferencia grande suele indicar un componente que falta o un problema de densidad/unidades (sobre todo con archivos RockSim). Los avisos de importación aparecen en la pestaña Informe.',
'La sección ⟦ui.sec.motor⟧ ofrece tres formas de elegir un motor. La curva de empuje del motor seleccionado se dibuja debajo de la lista.',
'Método',
'Cómo',  # 135
'Comentario',
'Lista integrada',
'Lista desplegable',
'AeroTech F10, G8ST, H13ST, I49N, Cesaroni Pro29/Pro38 de larga combustión. Marcados «(aprox.)»: curvas sintéticas solo para estudios preliminares.',
'Archivo local',  # 140
'RASP (.eng, se admiten varios motores por archivo) o RockSim (.rse, con curva de masa).',
'Escriba un nombre (F10, G8ST, H13…) y haga clic en «thrustcurve.org»',
'Consulta la base de datos pública y después descarga la curva oficial certificada del motor que elija. Requiere Internet.',
'Use siempre una curva oficial (archivo o thrustcurve.org) antes de confiar en las ganancias para un vuelo real. Las curvas integradas solo tienen órdenes de magnitud realistas.',
'Sección 3 en modo híbrido (TVC + canards)',  # 145
'7.1 Modos de control',
'Modo (en pantalla)',
'Controla',
'Cuándo usarlo',
'Nada',  # 150
'Vuelo de referencia: muestra la rapidez con que diverge el cohete sin control.',
'Cabeceo y guiñada durante la combustión',
'Cohetes sin aletas. Sin autoridad tras el fin de combustión; el alabeo no se puede controlar con un solo motor.',
'Cabeceo, guiñada y alabeo',
'Eficaz solo con velocidad; débil justo al salir de la rampa.',  # 155
'Todo',
'TVC a baja velocidad; los timones toman el relevo tras el fin de combustión y controlan el alabeo. La opción más robusta.',
'7.2 Parámetros del cardán (TVC)',
'Campo',
'Valor típico',  # 160
'Descripción',
'vacío',
'Posición del pivote del cardán desde la punta. Vacío = parte superior del motor.',
'Límite mecánico de cada eje.',
'Velocidad máxima, referida al ángulo del motor.',  # 165
'Retardo IMU + cálculo + PWM. Limita mucho las ganancias alcanzables.',
'Respuesta del servo en pequeña señal.',
'Error de montaje, para probar la robustez.',
'7.3 Parámetros de los timones móviles',
'Cuatro superficies idénticas dispuestas en cruz. Los campos geométricos están en milímetros; la posición del borde de ataque se mide desde la punta. Delante del CG actúan como canards (desestabilizadores pero eficaces); detrás del CG actúan como timones traseros (que además aportan estabilidad pasiva). El programa gestiona el signo automáticamente.',  # 170
'Posición axial del borde de ataque en la raíz.',
'Cuerda en la raíz, cuerda en la punta, envergadura, flecha',
'Cuerda en la raíz, cuerda en la punta, envergadura y flecha de una superficie.',
'Deflexión máx., velocidad del servo, latencia',
'Mismo significado que para el cardán.',  # 175
'Se añade al modelo de masas en la posición de los timones.',
'Placa plana, perfil simétrico o doble cuña: cambia la eficacia de sustentación y la resistencia.',
'Secciones Entorno y Auto-ajuste',
'Por defecto',
'Viento medio a 10 m; aumenta con la altitud (ley de potencia 1/7).',  # 180
'Dirección meteorológica (270 = viento del oeste).',
'Intensidad de la turbulencia aleatoria (0,5–2 en días racheados).',
'Ráfaga 1-cos / Inicio de la ráfaga',
'Amplitud e instante de una ráfaga lateral: una prueba de robustez clásica.',
'Longitud / inclinación de la rampa',  # 185
'Longitud de la rampa e inclinación respecto a la vertical.',
'Perturbación de cabeceo aplicada al salir de la rampa.',
'Frecuencia del bucle del ordenador de vuelo (la física siempre va a 1 kHz).',
'Ruido del sensor añadido a las velocidades medidas.',
'Altitud del lugar de lanzamiento (densidad del aire).',  # 190
'Pequeña asimetría de fabricación que hace girar a un cohete sin aletas.',
'El auto-ajuste calcula primero una trayectoria vertical nominal y después, cada 0,1 s, un modelo simplificado de la rotación del cohete: un término de inestabilidad a (rapidez con la que volcaría el cohete), una autoridad de control b (aceleración angular producida por un radián de deflexión) y un amortiguamiento c. Las ganancias se calculan para cada punto y se comprueban frente a la latencia y la dinámica de los servos para que los márgenes de fase y de ganancia sigan siendo aceptables.',
'Efecto',
'LQR (óptimo, recomendado) o asignación de polos (elección directa del amortiguamiento).',
'Más pequeño = actitud más rígida, deflexiones mayores.',  # 195
'Más pequeño = más amortiguamiento.',
'Parte de δmax usada para las correcciones nominales; el resto es un margen para las ráfagas.',
'Solo asignación de polos.',
'Objetivo de robustez teniendo en cuenta la latencia.',
'Separación entre los puntos de la tabla de ganancias.',  # 200
'no',
'Indexar la tabla por la velocidad del aire en lugar del tiempo.',
'Criterios de inclinación / ángulo de ataque / velocidad angular',
'Umbrales que definen la pérdida de estabilidad (comprobados antes del apogeo). El primero que se supera da t_inestable y z_inestable.',
'Haga clic en ⟦ui.btn.tune⟧. La pestaña ⟦ui.tab.gains⟧ muestra la tabla de programación (arriba) y dos gráficos (abajo).',  # 205
'Tabla de programación de ganancias y gráficos',
'Columna',
'Tiempo, velocidad, número de Mach, presión dinámica y empuje del punto de funcionamiento.',
'Iyy, Margen',
'Inercia de cabeceo y margen estático en ese instante.',  # 210
'Inestabilidad (a > 0 = vuelca) y autoridad de control. El control está garantizado mientras b × δmax sea claramente mayor que a × unos pocos grados.',
'Ganancias PID de cabeceo y guiñada (relaciones adimensionales: idénticas con ángulos en grados o en radianes).',
'Kp alabeo, Kd alabeo',
'Ganancias de alabeo (solo timones).',
'ωn, MF, MG, Margen de retardo',  # 215
'Frecuencia en lazo cerrado, margen de fase, margen de ganancia y retardo adicional tolerado.',
'⟦note.ok⟧, ⟦note.lowPm⟧, ⟦note.limitedAuthority⟧, ⟦note.tvcNoThrust⟧, ⟦note.noAuthority⟧…',
'Colores de las filas: **rojo** = sin control garantizado en ese punto; **naranja** = controlable pero con margen de fase inferior a 30° o inestable con la latencia. Un pico de Kp al final de la combustión es normal: el empuje cae a cero, por lo que las ganancias deben aumentar para mantener el mismo efecto.',
'Haga clic en ⟦ui.btn.simulate⟧. Si las ganancias aún no están calculadas, se calculan primero. El cohete se mueve en directo en la vista 3D durante el cálculo; ⟦ui.btn.stop⟧ lo interrumpe.',
'11.1 La vista 3D',  # 220
'Fase propulsada: el cardán mantiene el cohete vertical',
'**Ratón**: arrastre para girar alrededor del cohete y use la rueda para el zoom.',
'**Cuadrícula del suelo**: fija en el espacio; eje rojo = este, eje verde = norte, línea amarilla = vertical (consigna).',
'**Flechas**: rojo = empuje (termina en la tobera y se inclina con el cardán), azul = fuerza normal aerodinámica aplicada en el CP, verde = velocidad del aire dibujada desde la ojiva.',
'**Piezas animadas**: el motor gira alrededor de su pivote; los timones móviles (cian) giran alrededor de su eje.',  # 225
'Detalle del HUD',
'11.2 Barra de reproducción',
'Barra de reproducción y barra de estado',
'Control',
'Acción',  # 230
'Reproducir / pausar.',
'Velocidad de reproducción respecto al tiempo real.',
'Cursor',
'Arrástrelo a cualquier instante: la vista 3D, el panel de detalle y los cursores de los gráficos lo siguen.',
'⟦ui.btn.toBurnout⟧ / ⟦ui.btn.toInstab⟧',  # 235
'Salta al fin de combustión / a la pérdida de estabilidad detectada.',
'Justo después de la pérdida de estabilidad (solo TVC, 0,6 s tras el fin de combustión)',
'En esta imagen el motor se ha apagado (no hay flecha roja); la fuerza aerodinámica (azul) actúa delante del CG y hace volcar el cohete. El ángulo de ataque llega a 30° y la fase del HUD es ⟦phase.coast⟧.',
'Panel de telemetría (vuelo TVC)',
'Gráfico',  # 240
'Qué observar',
'Altitud z(t)',
'Apogeo y forma de la trayectoria.',
'Velocidad vertical',
'Velocidad vertical y velocidad del aire; una caída brusca de v_z tras el fin de combustión revela un vuelco.',  # 245
'Mach y presión dinámica',
'La eficacia de los timones crece con q.',
'Cabeceo / guiñada frente a la consigna',
'Deben mantenerse cerca de 0° mientras actúa el control.',
'Alabeo',  # 250
'Ángulo (±180°) y velocidad de alabeo. Un diente de sierra indica una rotación continua (solo TVC).',
'Órdenes de los actuadores',
'Ángulos del cardán ordenados y reales, timón 1 y límites ±δmax. Curvas pegadas a los límites = saturación.',
'Margen estático dinámico',
'Evolución del margen estático al desplazarse el CG y cambiar el Mach.',  # 255
'Ángulo de ataque α e inclinación',
'El indicador más claro de la pérdida de control.',
'Líneas verticales: **amarillo** = instante de reproducción; **gris discontinuo** = fin de combustión y apogeo; **rojo discontinuo** = pérdida de estabilidad. Todos los gráficos comparten el mismo eje de tiempo.',
'Informe de texto',
'La pestaña Informe reúne, en texto que se puede copiar: los resultados del vuelo (apogeo, velocidad y Mach máximos, q y aceleración máximas, velocidad de salida de la rampa, fin de combustión, inclinación máxima, saturación del TVC, t_inestable / z_inestable y causa, duración del vuelo y distancia de impacto), todos los avisos, la lista cronológica de eventos, el resumen del auto-ajuste y la lista detallada de componentes del cohete con las contribuciones aerodinámicas.',  # 260
'Avisos que conviene leer: velocidad de salida de rampa baja (típica de los motores de larga combustión), deriva de alabeo estimada en modo solo TVC, autoridad limitada, saturación del TVC, aproximación transónica por encima de Mach 0,8.',
'Botones de acción y de exportación',
'Botón',
'Archivo',
'Contenido',  # 265
'Cabecera C/C++ para Arduino, Teensy, ESP32, STM32: tablas de ganancias, límites de los actuadores, tiempo de combustión y una función de interpolación en línea `gains_lookup()`.',
'Los mismos datos más el modelo lineal y los márgenes en cada punto, para scripts o herramientas propias.',
'telemetria.csv',
'Telemetría simulada completa (100 Hz, separador «;») para compararla con los registros de vuelo reales en una hoja de cálculo.',
'14.1 Usar la cabecera en su firmware',  # 270
'Ley de control, por eje: δ = Kp·e + Ki·∫e·dt − Kd·gyro, donde e es el ángulo que hay que corregir (consigna = vertical) y gyro la velocidad angular medida en el mismo eje. Ejemplo:',
'tiempo desde el despegue',
'ganancias interpoladas',
'sin empuje: cardán en neutro',
'En `examples/firmware/tvc_controller/tvc_controller.ino` se incluye un sketch completo de ejemplo (anti-windup, frecuencia fija, bloqueo de servos cuando CTRL_OK = 0). Haga funcionar el ordenador de vuelo a la misma frecuencia que en la simulación.',  # 275
'`RocketSim-CLI.exe` (o `java -jar rocket-core.jar`) ejecuta toda la cadena sin ventana: resumen del cohete y del motor, tabla de ganancias, eventos, resultados del vuelo y exportaciones. Útil para estudios en serie. En una consola de Windows escriba primero `chcp 65001` para que los acentos se muestren correctamente.',
'Opción',
'.ork o .rkt (por defecto: cohete de demostración)',
'Nombre del motor (F10…) o archivo .eng/.rse',
'Lista los motores integrados',  # 280
'Idioma de los mensajes (por defecto: idioma del sistema)',
'Modo de control',
'Cardán: grados, °/s, segundos, metros desde la punta',
'Timones móviles (metros, grados)',
'Entorno y frecuencia del bucle',  # 285
'Método de ajuste e índice de la tabla',
'Masas adicionales, p. ej. 0.05@0.12,0.02@0.4',
'Archivos de salida',
'Cohete de demostración (Ø 54 mm, sin aletas, 600 g), AeroTech F10, viento 2 m/s, ajustes por defecto.',
'Escenario',  # 290
'Resultado',
'Lección',
'Pasivo (sin control)',
'Pérdida de estabilidad en t = 1,5 s, z = 17 m; apogeo de solo 41 m.',
'El control activo es imprescindible.',  # 295
'Solo TVC',
'Inclinación < 1,2° durante toda la combustión; pérdida de estabilidad en t = 7,97 s, z = 287 m (0,57 s tras el fin de combustión); apogeo 359 m. El cohete gira en alabeo.',
'El TVC solo no protege la fase balística.',
'Solo canards (timones a 160 mm)',
'Perdido en t = 1,7 s, z = 18 m: al salir de la rampa a 7 m/s, los timones casi no tienen autoridad.',  # 300
'Los timones solos necesitan velocidad (rampa larga o motor potente).',
'Híbrido TVC + canards',
'Vuelo estable hasta el apogeo (≈ 329 m), alabeo controlado.',
'La mejor combinación para cohetes sin aletas con motor de larga combustión.',
'Modo híbrido tras el fin de combustión: los canards (cian) mantienen el cohete vertical',  # 305
'Telemetría en modo híbrido: actitud mantenida hasta el apogeo',
'16.1 Qué cambiar si se pierde la estabilidad',
'**Durante la combustión**: reducir la latencia, aumentar la frecuencia del bucle, aumentar δmax, retrasar el pivote (brazo de palanca más largo) o adelantar masas (CG más adelante).',
'**Tras el fin de combustión**: añadir timones móviles (modo híbrido), añadir pequeñas aletas fijas o desplegar la recuperación antes del t_inestable previsto.',
'**Saturación**: si las curvas de los actuadores tocan ±δmax, el cohete es demasiado inestable para el hardware: reduzca la inestabilidad (CG más adelante) en lugar de las ganancias.',  # 310
'Síntoma',
'Causa / solución',
'La vista 3D está negra o vacía',
'Controlador gráfico sin soporte 3D. Actualice el controlador; en una máquina virtual active la aceleración 3D.',
'«Error de importación» al abrir un archivo',  # 315
'El archivo no es un documento OpenRocket/RockSim o está dañado. Vuelva a guardarlo desde OpenRocket.',
'La masa o el CG difieren de OpenRocket',
'Consulte los avisos del informe (componentes ignorados, radio desconocido). Use masas impuestas en OpenRocket para las piezas complejas.',
'«thrustcurve.org inaccesible»',
'Sin Internet o con proxy. Descargue el archivo .eng con un navegador y use ⟦ui.cfg.importMotor⟧.',  # 320
'Campo con borde rojo',
'Número no válido. Use cifras con «.» o «,» como separador decimal.',
'Muchas filas naranjas en la pestaña Ganancias',
'Latencia demasiado alta para este cohete: redúzcala o aumente la frecuencia del bucle.',
'Acentos ilegibles en RocketSim-CLI',  # 325
'Escriba `chcp 65001` en la consola antes de ejecutar.',
'Las curvas de motor integradas son aproximadas; use curvas oficiales para vuelos reales.',
'La aerodinámica transónica y supersónica es aproximada (aviso por encima de Mach 0,8).',
'Los cohetes de varias etapas y los boosters se simulan como un solo cuerpo; no hay separación de etapas.',
'La estimación de actitud del ordenador de vuelo es ideal (solo ruido y sesgo del giróscopo opcionales); no se simulan los errores reales de fusión de sensores.',  # 330
'Con archivos RockSim, compruebe masa y CG tras la importación (las convenciones de unidades varían según la versión).',
'RocketSim es una herramienta de diseño y aprendizaje. Las ganancias deben validarse en banco de pruebas (ensayos estáticos del cardán, hardware en el bucle) y después mediante vuelos progresivos, respetando el código de seguridad de su asociación nacional de cohetería y la normativa local.',
'Término',
'Definición',
'6-GDL',  # 335
'Seis grados de libertad: 3 traslaciones + 3 rotaciones.',
'Apogeo',
'Punto más alto de la trayectoria.',
'Fin de combustión (burnout)',
'Fin del empuje del motor.',  # 340
'Calibre',
'Unidad de longitud igual al diámetro del cuerpo.',
'Presión dinámica q',
'½ρV²; las fuerzas aerodinámicas son proporcionales a ella.',
'Regulador lineal cuadrático: método de control óptimo usado para obtener las ganancias PID.',  # 345
'Margen de fase',
'Indicador de robustez; 40° o más es confortable.',
'Velocidad del servo (slew rate)',
'Velocidad angular máxima de un servo.',
'Tip-off',  # 350
'Perturbación de rotación al salir el cohete de la rampa.',
'Ángulo de ataque α',
'Ángulo entre el eje del cohete y la velocidad del aire.',
'RocketSim 6-DOF – Manual de usuario',
'Página ',  # 355
]
