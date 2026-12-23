# Asset registry

Every asset of J's Agents: where it is, what it is, how the mod uses it, where it came from and who made it. A pull
request that adds, replaces or removes one updates this file in the same pull request. See
[AI_POLICY.md](AI_POLICY.md), rules 5 and 6.

An **AI-generated** asset is temporary: it helps the mod be built and played while it is built, and it is meant to be
replaced by one a person made. A hand-made replacement is always welcome. **Datagen** is what the mod's own `runData`
writes from the declarations in its code. Language files and the book's Markdown are text, not assets.

| Asset | What it is | Where and how it is used | Origin | Made by |
| --- | --- | --- | --- | --- |
| `docs/brand/*.png` | The mod's logo and square icon | The README and the mod's pages | AI-generated | AI assistant, with a generator script; the letters of the logo are the Minercraftory font by Jayvee D. Enaguas (GrandChaos9000), CC BY-SA 3.0, https://www.dafont.com/minercraftory.font, and the logo is shared under CC BY-SA 3.0 too |
| `src/main/resources/jsagents_{logo,icon}.png` | The mod's logo and square icon | The mods list | AI-generated | AI assistant, with a generator script; the letters of the logo are the Minercraftory font by Jayvee D. Enaguas (GrandChaos9000), CC BY-SA 3.0, https://www.dafont.com/minercraftory.font, and the logo is shared under CC BY-SA 3.0 too |
| `src/main/resources/assets/jsagents/textures/gui/mark/*.png` | The marks of Brent, GFT and Orion, for a light ground and for a dark one | Beside what each says, at the head of its window, on the book's cover | AI-generated | AI assistant, with a generator script |
| `src/main/resources/assets/jsagents/textures/gui/art/*.png` | Brent's feather, GFT's ring and Orion's star drawn as pictures, large and small | The page a window opens on, the head of its list and beside what each agent says | AI-generated | AI assistant, with a generator script |
| `src/main/resources/assets/jsagents/textures/gui/program/**/*.png` | The icons of the six programs, in the look of each system's desktop | Desktops, menus, taskbars and window titles of J's Computers | AI-generated | AI assistant, with a generator script |
| `src/main/resources/assets/jsagents/textures/item/handbook.png` | The book as an item | The inventory | AI-generated | AI assistant, with a generator script |
| `src/main/resources/assets/jsagents/guide/styles/handbook.json` | The book's cover, paper and colours | The book when it is read | AI-generated | AI assistant, with a generator script |
| `src/generated/resources/assets/jsagents/models/item/*.json` | The item's model | The inventory | Datagen | The mod's data generation |
| `src/generated/resources/assets/jsagents/palettes/**/*.json` | The colours of the windows, the terminals and the screens | Everything the mod draws; a resource pack may change them | Datagen | The mod's data generation |
