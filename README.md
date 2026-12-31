# ironmod

Addon de [Create](https://modrinth.com/mod/create) con trajes mecánicos modulares.
Versión 0.11.1: el traje de maletín y la pulsera de rayos.

## Requisitos

- Minecraft 1.21.1 con NeoForge 21.1.219 o posterior
- Create 6.0.10

No necesita Curios ni Create Aeronautics.

## Descargar el .jar

Cada vez que se sube un cambio, GitHub compila el mod solo:
pestaña **Actions** → la compilación más reciente en verde → **Artifacts** → `ironmod-jar`.
Descomprime el zip y copia el `.jar` en tu carpeta `mods`.

## Controles

| Tecla | Acción |
|---|---|
| G | Desplegar o replegar el traje / sacar el guantelete |
| R | Disparar (blaster del traje o pulsera) |
| V | Sigilo (con dron) |
| J | Abrir la ranura de artefacto (también hay un botón ⚙ en el inventario) |
| Doble salto | Volar (con propulsor) |
| Correr volando | Acelerar (con megapropulsor) |

## Qué hay

- **Pórtico de armado:** ponte en medio para vestirte y cambiar colores y módulos (necesita 3x3 libres).
- **Maletín:** se puede dejar en el suelo (agachado y clic); al tocarlo te vistes. También clic derecho o G. El traje entra como un set único; tu armadura pasa al inventario
  (si no cabe, no se despliega). Al quedarse sin resistencia se repliega.
- **Estación de trajes:** colores por pieza (principal, secundario, luces) y cinco ranuras de módulo.
- **Módulos:** visor, blindaje, batería, dron de sigilo, blaster, blaster pesado, propulsor, megapropulsor.
- **Mesa de reparación:** necesita rotación (ejes por los lados). Repara y recarga despacio.
- **Pulsera de rayos:** funciona sola, sin traje.
- **Ponder:** maletín, estación y mesa.

## Probar en modo creativo

Todo está en la pestaña creativa **Iron Mod**.

## Pendiente

- Trajes por piezas, nanotecnología (con su cápsula de reparación) y traje que vuela hacia ti.
- Extras opcionales para Create Aeronautics.

## Desarrollo

Las texturas, modelos, recetas, idiomas y escenas de Ponder se generan con
`python3 tools/gen_assets.py` (necesita Pillow). Edita ese archivo, no los generados.
El modelo 3D y las texturas del traje están en `tools/suit_art.py`; para verlo sin abrir el juego:
`python3 tools/preview_suit.py traje.png`.

La estructura del proyecto parte de la plantilla MDK de NeoForge (`TEMPLATE_LICENSE.txt`).
