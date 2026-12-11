# DAYFLOW guidebook

## 1. Every day

| I want to | Do this |
|---|---|
| Start DAYFLOW | Double-click `start-dayflow.cmd` (portable version: `DAYFLOW.exe`) |
| See the desktop | Press **Win + D** |
| Open the full app | Double-click the wolf near the clock (it may be under the **^** arrow) |
| Stop DAYFLOW | Right-click the wolf, **Exit DAYFLOW**, or run `stop-dayflow.cmd` |

Run either version, not both. They share the same data. You do not need to run `setup.cmd` again.

## 2. Using the widgets

| Widget | How it works |
|---|---|
| **Tasks** | Type at the bottom and press Enter. Click the circle to finish a task. Click its name to edit the date, priority or category. Hover and click the bin to delete: it goes at once, without asking. |
| **Calendar** | Click **+** to add an event on the selected day. Scroll the mouse wheel to change month. |
| **Focus** | Choose 15, 25 or 50, then press play. Scroll over it to change the length by 5 minutes. The square resets it. |
| **Notes** | Click and type; it saves itself. The buttons add a note, go to the next one, pin, and change colour. |
| **Music** | Play something in another app, then use previous, pause and next. |
| **Weather** | Click **Choose a city** to set it up. |
| **Dock** | Each icon opens that page of the full app. |

## 3. Arranging the widgets

1. Right-click any widget and choose **Edit layout**.
2. Drag to move. Drag the bottom-right corner to resize. Click the red **x** to hide.
3. Right-click a widget and choose **Finish editing layout**.

To bring back a hidden widget, or turn on **Progress** and **System monitor**: full app, **Widgets**.
If the layout gets messy: wolf menu, **Restore widget layout**.

## 4. Changing the look

Full app, **Wallpaper**: move the sliders or pick a preset (Wolf Moon, Blizzard, Aurora Night, Silent Frost, Ember). You see it live. Click **Apply** to keep it or **Cancel changes** to go back. **Use my picture** sets your own image.

Full app, **Widgets**: light or dark glass, frosting, text size and clock style.

## 5. Music, weather and privacy

All of this is in the full app, **Connections**.

- **Music and snow that reacts to sound:** your saved settings already have both switched on, so they start with DAYFLOW. Sound is analysed in memory only: no microphone, no recording, no upload. Untick the box or click **Disconnect** to turn them off.
- **Weather:** type your city, click **Find city**, then click your city in the list. The city name and a rounded location go to Open-Meteo.

Expecting company? Full app, **Widgets**, **Hide personal text on desktop widgets**.

## 6. Keeping your data safe

Back up once a week: full app, **Settings**, **Back up**. Restoring is in the same place, and it saves your current data first.
Your data is in `%LOCALAPPDATA%\DAYFLOW\offline`. Do not delete that folder.

## 7. When something goes wrong

| Problem | Fix |
|---|---|
| No widgets | Wolf menu, **Show desktop widgets** |
| A widget is in the wrong place | Wolf menu, **Restore widget layout** |
| Wallpaper missing or frozen | Wolf menu: check **Pause animation** is off, then **Restart wallpaper** |
| Animation stops behind a big window | Normal. It pauses to save power |
| Laptop slow or hot | Wolf menu, **Performance**, **Eco** or **Still** |
| Music widget empty | Start a song first, then check **Connections** |
| Windows warns about the app | The portable version is unsigned. If it is your own copy: **More info**, **Run anyway** |
| It will not start | Run `stop-dayflow.cmd`, then `start-dayflow.cmd` |
| Still broken | Run `safe-mode.cmd`, then `diagnose.cmd`, and send Claude what it prints |

## 8. Start with Windows, or remove it

- **Start automatically:** full app, **Settings**, tick **Start DAYFLOW when I sign in**.
- **Remove:** untick that box, exit DAYFLOW, then delete the program folder. Your tasks and notes stay until you also delete the data folder in section 6.

Some features are not fully tested yet; `docs/TEST_REPORT.md` lists which.
