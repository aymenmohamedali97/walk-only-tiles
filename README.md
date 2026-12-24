# Walk-Only Tiles

Mark tiles so that left-clicking them always walks there, instead of picking up items dropped on them.

## Usage

- **Shift + right-click** a tile and choose **Set walk-only Tile**. Do the same on a marked tile to choose **Unset walk-only Tile**.
- Left-clicking an item on a marked tile walks. To pick the item up, right-click it and choose **Take**, which is below **Walk here**.

Marks are saved between sessions and also work in instances. NPCs, players and objects on a marked tile keep their normal left-click, and using an item or spell on a ground item works as normal.

The outline, fill and menu text color can be changed in the plugin's settings.

## Limitations

- **Walk here** goes to the tile under the cursor. If an item is tall enough to overlap the next tile and you click that part, you walk to the next tile.
- Tiles on boats can't be marked.
