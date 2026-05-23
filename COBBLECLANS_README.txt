════════════════════════════════════════════════════════════════════════════════
                        C O B B L E C L A N S  v1.0
              Sistema MMORPG de Clanes — Minecraft 1.21.1 Fabric
                           Cobblemon 1.7.3 Integration
════════════════════════════════════════════════════════════════════════════════

DESCRIPCIÓN GENERAL
───────────────────
CobbleClans añade un sistema completo de clanes estilo MMORPG a tu servidor
de Cobblemon. Los jugadores forman clanes, cooperan en misiones semanales,
acumulan recompensas en la Bóveda, y compiten en guerras con combate PvP +
batallas Pokémon. Todo gestionado desde GUIs tipo cofre, sin menús de texto.

INSTALACIÓN
───────────
1. Pon el JAR de Cobblemon 1.7.3 en la carpeta /libs/ del proyecto.
2. Compila con: .\gradlew.bat build
3. Copia el .jar de /build/libs/ a la carpeta /mods/ de tu servidor.
4. La configuración se genera en config/cobbleclans/config.json al iniciar.

════════════════════════════════════════════════════════════════════════════════
                           COMANDOS DE JUGADOR
════════════════════════════════════════════════════════════════════════════════

COMANDOS GENERALES
──────────────────
  /clan                           → Abre el menú principal del clan.
  /clanes                         → Alias de /clan (mismo efecto).
  /clan menu                      → Abre el menú principal.
  /clan top                       → Abre el ranking de temporada.
  /clan info <nombre>             → Muestra info pública de otro clan en chat.

CREAR / UNIRSE / SALIR
──────────────────────
  /clan create <nombre> <tag>     → Crea un nuevo clan. Tú serás el LÍDER.
                                    Nombre: 3-24 chars. Tag: 2-6 chars.
                                    Ejemplo: /clan create LosDragones DRAG

  /clan join <nombre_del_clan>    → Te unes a un clan abierto (sin invitación).
                                    Solo funciona si el clan tiene isOpen=true.

  /clan leave                     → Sales del clan actual.
                                    Si eres LÍDER y hay miembros, debes
                                    transferir primero (/clan promote).

  /clan disband confirm           → Disuelve el clan permanentemente.
                                    Solo el LÍDER puede ejecutarlo.

GESTIÓN DE MIEMBROS
────────────────────
  /clan invite <jugador>          → Invita a un jugador online.
                                    Requiere rango CAPITÁN o superior.
                                    El jugador recibe mensaje para usar /clan join.

  /clan kick <jugador>            → Expulsa a un miembro del clan.
                                    Requiere rango SUBLÍDER o superior.
                                    No puedes expulsar a alguien de rango igual o mayor.

  /clan promote <jugador>         → Sube el rango de un miembro.
                                    Solo puedes promover a rangos menores que el tuyo.
                                    RECLUTA → MIEMBRO → CAPITÁN → SUBLÍDER → LÍDER

  /clan demote <jugador>          → Baja el rango de un miembro.
                                    Mismas restricciones que promote.

GUERRA
──────
  /clan war <nombre_del_clan>     → Desafía a otro clan a una guerra.
                                    Requiere: SUBLÍDER+, 3+ miembros online,
                                    sin cooldown activo, nivel similar (máx ±20).

  /clan waraccept                 → Acepta un desafío de guerra pendiente.
                                    Solo el SUBLÍDER+ del clan retado puede aceptar.
                                    Tiempo límite: 3 minutos desde el desafío.

  /clan wardecline                → Rechaza un desafío de guerra pendiente.

PERSONALIZACIÓN
───────────────
  /clan setdesc <texto>           → Cambia la descripción pública del clan.
                                    Máximo 100 caracteres.

  /clan setemblema <material>     → Cambia el icono del clan en la GUI.
                                    Ejemplo: /clan setemblema diamond_sword
                                    Usa el nombre de un material de Minecraft.

  /clan board post <mensaje>      → Publica un mensaje en el Tablón del clan.
                                    Requiere rango CAPITÁN o superior.

════════════════════════════════════════════════════════════════════════════════
                          COMANDOS DE ADMINISTRADOR
════════════════════════════════════════════════════════════════════════════════
Requieren nivel de operador 2+ o permiso LuckPerms: cobbleclans.admin

PANEL ADMIN
───────────
  /clanadmin                      → Abre el panel de administración GUI.

TEMPORADA
─────────
  /clanadmin season end           → Termina la temporada actual inmediatamente
                                    y lanza la ceremonia de fin de temporada.

  /clanadmin season reset         → Resetea estadísticas de todos los clanes
                                    sin terminar la temporada.

GESTIÓN DE CLANES (admin)
─────────────────────────
  /clanadmin clan delete <nombre> → Elimina un clan forzosamente.
                                    Todos los miembros quedan sin clan.

  /clanadmin clan setlevel <clan> <nivel>
                                  → Establece el nivel de un clan (1-50).

GUERRAS (admin)
───────────────
  /clanadmin war cancel <clan>    → Cancela la guerra activa de ese clan.

MISIONES
────────
  /clanadmin mission create <tipo> <objetivo> <recompensaCoins>
                                  → Crea una nueva misión semanal.
                                    Tipos: PVP CAPTURE BOSS GATHER EXPLORE EVENT WAR COMMUNITY
                                    Ejemplo: /clanadmin mission create CAPTURE 50 5000

  /clanadmin mission delete <titulo>
                                  → Elimina una misión por su título exacto.

ARENAS DE GUERRA
────────────────
  /clanadmin arena create <nombre> <mundo>
                                  → Crea una nueva arena de guerra.
                                    Ejemplo: /clanadmin arena create ArenaVerde world

  /clanadmin arena spawn <arena> <tipo> <equipo>
                                  → Guarda tu posición actual como spawn de guerra.
                                    tipo:   lobby | pvp | pokemon
                                    equipo: a | b
                                    Ejemplo (parado en el punto):
                                      /clanadmin arena spawn ArenaVerde lobby a
                                      /clanadmin arena spawn ArenaVerde lobby b
                                      /clanadmin arena spawn ArenaVerde pvp a
                                      /clanadmin arena spawn ArenaVerde pvp b
                                      /clanadmin arena spawn ArenaVerde pokemon a
                                      /clanadmin arena spawn ArenaVerde pokemon b
                                    (Puedes añadir múltiples spawns por equipo)

CONFIGURACIÓN
─────────────
  /clanadmin reload               → Recarga config.json en caliente.

════════════════════════════════════════════════════════════════════════════════
                          SISTEMA DE RANGOS
════════════════════════════════════════════════════════════════════════════════

RANGO        COLOR    PERMISOS
──────────────────────────────────────────────────────────────────────────────
LÍDER        Dorado   TODO: disolver, transferir, kick todos, configuración,
                      reclamar bóveda, declarar guerra, gestionar tablón.

SUBLÍDER     Amarillo Kick hasta CAPITÁN, invite, declarar guerra,
                      aceptar/rechazar guerra, reclamar bóveda, tablón.

CAPITÁN      Verde    Invitar miembros, publicar en tablón, ver bóveda.

MIEMBRO      Gris     Ver stats, ver tablón (solo lectura), participar en guerras.

RECLUTA      Oscuro   Solo ver info básica del clan. Sin permisos de gestión.

════════════════════════════════════════════════════════════════════════════════
                          SISTEMA DE GUERRAS
════════════════════════════════════════════════════════════════════════════════

FLUJO COMPLETO
──────────────
1. DESAFÍO       Un SUBLÍDER+ usa /clan war <clan>. El rival tiene 3 minutos
                 para aceptar con /clan waraccept o rechazar con /clan wardecline.

2. COUNTDOWN     Al aceptar, cuenta regresiva de 60 segundos con anuncios
                 en chat a todos los jugadores del servidor.

3. TELEPORT      Todos los miembros online (hasta maxParticipants por lado)
                 son teleportados al lobby de la arena asignada aleatoriamente.

4. PvP           Combate PvP en la arena durante X segundos (configurable, por
                 defecto 5 min). Cada kill suma 1 punto PvP al equipo.
                 SIN buffs especiales — 100% balanceado.

5. SELECCIÓN     Al terminar el PvP, el sistema selecciona aleatoriamente 3
                 representantes de cada clan para las batallas Pokémon.
                 Esto garantiza que todos deban estar preparados.

6. POKÉMON       Los 3 representantes de cada clan pelean en batallas 1v1
                 Pokémon nativas de Cobblemon. El clan con más victorias gana.
                 Usa /pokebattle <rival> para iniciar el combate.

7. RESULTADO     Se anuncia el ganador. El clan perdedor cede hasta el 25%
                 de su Bóveda Semanal al ganador (si no tiene cooldown de robo).
                 Ambos clanes ganan XP. Ambos entran en cooldown de guerra.

RESTRICCIONES ANTI-ABUSO
─────────────────────────
• Cooldown de guerra: 24h (configurable) entre guerras del mismo clan.
• Cooldown de robo de bóveda: 48h. Un clan no puede ser robado dos veces seguidas.
• Diferencia máxima de nivel: 20 niveles (para evitar bullying).
• Protección de clan nuevo: 3 días inmune a guerras al crearse.
• Mínimo 3 miembros online para declarar guerra.
• Combat-log: desconectarse durante guerra PvP da 1 punto al rival.

════════════════════════════════════════════════════════════════════════════════
                          MISIONES SEMANALES
════════════════════════════════════════════════════════════════════════════════

Las misiones NO dan ítems directamente. Llenan la Bóveda Semanal del clan.

TIPOS DE MISIÓN
───────────────
  PVP         Eliminar jugadores de otros clanes en PvP.
  CAPTURE     Capturar Pokémon (puede filtrarse por tipo, ej: Fuego).
  BOSS        Derrotar Pokémon salvajes raros/jefes.
  GATHER      Recolectar bloques o ítems (detectado por evento de juego).
  EXPLORE     Visitar biomas diferentes.
  EVENT       Misiones de evento especial (configuradas por staff).
  WAR         Ganar batallas PvP Pokémon en guerras.
  COMMUNITY   Objetivos de toda la comunidad del clan.

RESET SEMANAL
─────────────
Automático cada Lunes 00:00 UTC. Resetea:
• Progreso de todas las misiones (los contadores vuelven a 0).
• Contenido de la Bóveda Semanal de cada clan.
• Notificación global al servidor.

════════════════════════════════════════════════════════════════════════════════
                          BÓVEDA SEMANAL
════════════════════════════════════════════════════════════════════════════════

• Se llena automáticamente al completar misiones.
• Solo el LÍDER y SUBLÍDER pueden reclamar la bóveda.
• Al reclamar, las recompensas se dividen entre los miembros online.
• Los clanes ganadores de guerra roban hasta el 25% de la bóveda enemiga.
• Cooldown de robo: 48h — ningún clan puede ser robado dos veces seguidas.
• Tipos de contenido: monedas, tickets, shards, rare candies, ítems especiales.

════════════════════════════════════════════════════════════════════════════════
                          RANKINGS Y TEMPORADAS
════════════════════════════════════════════════════════════════════════════════

FÓRMULA DE SCORE
────────────────
  Score = (Guerras ganadas × 3)
        + (Victorias Pokémon × 2)
        + (Misiones completadas × 1)
        + (Defensas ganadas × 2)
        + (Nivel del clan × 1)

TEMPORADAS
──────────
• Cada temporada tiene una duración configurada en config.json.
• Al terminar, se genera un historial permanente en:
  config/cobbleclans/seasons/season_N_history.json
• Se abre automáticamente la GUI de Ceremonia a todos los jugadores online.
• Las estadísticas se resetean para la nueva temporada.

RECOMPENSAS POR TEMPORADA
──────────────────────────
  #1 — Campeón:    Título, tag dorado [★], Pokémon shiny, partículas doradas.
  #2 — Finalista:  Título, rare candies ×50.
  #3 — 3er lugar:  Título, rare candies ×25.
  Participación:   Badge de temporada, rare candies ×10.

════════════════════════════════════════════════════════════════════════════════
                          CONFIGURACIÓN (config.json)
════════════════════════════════════════════════════════════════════════════════

  maxClanMembers          Máx miembros por clan.             (default: 30)
  maxClanLevel            Nivel máximo del clan.             (default: 50)
  minNameLength           Mín largo del nombre de clan.      (default: 3)
  maxNameLength           Máx largo del nombre de clan.      (default: 24)
  minTagLength            Mín largo del tag.                 (default: 2)
  maxTagLength            Máx largo del tag.                 (default: 6)
  warCooldownHours        Horas entre guerras (mismo clan).  (default: 24)
  warMaxLevelDiff         Diferencia máx de nivel para war.  (default: 20)
  warMinMembersOnline     Mín miembros online para war.      (default: 3)
  warMaxParticipants      Máx jugadores por lado en war.     (default: 10)
  pvpDurationSeconds      Duración de la fase PvP en war.    (default: 300)
  pokemonRepsCount        Representantes Pokémon por clan.   (default: 3)
  vaultStealPercent       % de bóveda robable en war.        (default: 25)
  vaultStealCooldownHours Cooldown entre robos de bóveda.    (default: 48)
  boardMessageTtlDays     Días de vida de msgs del tablón.   (default: 7)
  boardMaxMessages        Máx mensajes en el tablón.         (default: 20)
  seasonNumber            Número de temporada actual.        (default: 1)
  seasonName              Nombre de la temporada actual.     (default: "Temporada 1")
  seasonEndTimestamp      Timestamp Unix (ms) de fin de temp.(default: 0 = no auto-fin)
  prefix                  Prefijo de mensajes del mod.       (default: "&7[&6CobbleClans&7] ")

════════════════════════════════════════════════════════════════════════════════
                       CONFIGURAR UNA ARENA PASO A PASO
════════════════════════════════════════════════════════════════════════════════

1. Crea la arena:
     /clanadmin arena create MiArena world

2. Ve al punto de spawn del lobby del equipo A, ejecuta:
     /clanadmin arena spawn MiArena lobby a
   Ve al punto del equipo B:
     /clanadmin arena spawn MiArena lobby b

3. Ve a los spawns de la zona PvP:
     /clanadmin arena spawn MiArena pvp a
     /clanadmin arena spawn MiArena pvp b

4. Ve a los spawns de batallas Pokémon:
     /clanadmin arena spawn MiArena pokemon a
     /clanadmin arena spawn MiArena pokemon b

5. Activa la arena desde /clanadmin → GUI de Arenas → Click en la arena.

6. ¡Listo! La arena aparecerá en rotación automática para las guerras.

════════════════════════════════════════════════════════════════════════════════
                          ESTRUCTURA DE ARCHIVOS
════════════════════════════════════════════════════════════════════════════════

  config/cobbleclans/
  ├── config.json                  Configuración global
  ├── clans/
  │   └── <uuid>.json              Un archivo JSON por clan
  ├── missions.json                Misiones configuradas por el staff
  ├── arenas.json                  Arenas de guerra
  └── seasons/
      └── season_N_history.json   Historial permanente de cada temporada

════════════════════════════════════════════════════════════════════════════════
                              BUGS CORREGIDOS v1.0
════════════════════════════════════════════════════════════════════════════════

01. Item theft via drag — BaseGui bloqueaba click pero no drag/shift-click.
02. Memory leak CLICK_MAPS — no se limpiaban al cerrar GUI. Ahora en onClosed().
03. Shift-click bypass — quickMove no bloqueaba correctamente todos los casos.
04. Week reset incorrecto — getDayOfYear()/7 no es semana ISO. Corregido.
05. Doble-complete de misión — loop no rompía al completar, podía contar 2×.
06. MissionStorage no persistía completedBy — perdido en reinicios.
07. ConcurrentModificationException — tickSessions iteraba el mapa vivo.
08. Empate sin ganador — clanAWon() devolvía false en empate. Ahora retador gana.
09. finishWar() llamable múltiples veces — race condition. Guard de fase FINISHED.
10. enrollClanMembers contaba offline hacia el límite — menos jugadores enrollados.
11. World identifier incorrecto — "minecraft:world" vs nombre bare.
12. Cooldown de guerra no persistía — se aplicaba antes de save(), se sobreescribía.
13. Cooldown del defensor no verificado — solo se verificaba el retador.
14. Fórmula de XP/nivel incorrecta — siempre calculaba desde nivel 1.
15. Listas null tras deserialización Gson — crash NPE en clanes cargados de disco.
16. unbindPlayer no llamado en todos los flows de expulsión — stale map entries.
17. History saved después de reset — historial mostraba 0 stats.
18. SeasonManager doble-tick — tick() del SeasonManager dentro del tick() del mod.
19. ItemStack mostraba atributos NBT — atributos no ocultados. Corregido.
20. LoreComponent con lista vacía — podía lanzar excepción en algunas builds.
21. server null en tick events — ticks arrancan antes de SERVER_STARTED.
22. EXECUTOR.shutdown() sin awaitTermination — pérdida de datos en apagado.

════════════════════════════════════════════════════════════════════════════════
                    CobbleClans v1.0 — Todos los derechos reservados
════════════════════════════════════════════════════════════════════════════════

════════════════════════════════════════════════════════════════════════════════
                          CHAT DE CLAN (CLANCHAT)
════════════════════════════════════════════════════════════════════════════════

El chat de clan permite comunicarse de forma privada solo con los miembros
del clan. Basado en el patrón de StaffChatCommand del mod staff2.

CÓMO FUNCIONA
─────────────
Cuando el toggle está ACTIVADO, todos tus mensajes de chat normal son
interceptados antes de enviarse al chat global y redirigidos al canal
privado del clan. Nadie fuera del clan puede verlos.

Formato del mensaje:
  [TAG] Rango ▸ Jugador: mensaje

Ejemplo:
  [DRAG] Líder ▸ Steve: ¡Todos al lobby para la guerra!

COMANDOS DE CHAT
────────────────
  /clan chat               → Toggle ON/OFF del chat de clan.
                             Notifica al jugador del estado actual.

  /clan chat <mensaje>     → Envía UN mensaje al chat de clan SIN activar
                             el toggle permanente.
                             Útil para mensajes rápidos sin cambiar de modo.

  /cc                      → Alias corto para toggle (igual que /clan chat).
                             Patrón: /sc del staff2 mod.

  /cc <mensaje>            → Alias corto para mensaje directo.

TOGGLE DESDE GUI
────────────────
En el menú principal del clan (/clan menu), slot 47 (fila inferior):
• Bloque VERDE  = Chat de clan ACTIVADO
• Bloque GRIS   = Chat de clan DESACTIVADO
• Click para cambiar el estado

NOTAS IMPORTANTES
─────────────────
• Solo los miembros del clan reciben los mensajes del chat de clan.
• Si dejas el clan, el toggle se desactiva automáticamente.
• El toggle NO se resetea al desconectarse (persiste entre sesiones).
• Los mensajes del clan chat se registran en los logs del servidor
  con prefijo [CLANCHAT] para auditoría del staff.
• No requiere permisos especiales — disponible para todos los miembros.

