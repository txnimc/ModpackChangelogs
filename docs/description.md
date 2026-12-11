![Modpack Changelogs](https://raw.githubusercontent.com/txnimc/ModpackChangelogs/master/banner.png)

Modpack Changelogs gives your modpack a proper changelog screen, right on the title screen. When a new version of the pack comes out, players see what changed the next time they start the game, with a link to update.

![](https://raw.githubusercontent.com/txnimc/ModpackChangelogs/master/docs/divider.png)

<p align="center">
<a href="https://discord.gg/nRQKp3Thsz"><img src="https://img.shields.io/discord/790272037578473512?label=Luna%20Pixel&color=393939&labelColor=0843bf&style=for-the-badge&logo=discord&logoColor=white" alt="Luna Pixel Discord"></a>
<a href="https://discord.gg/kS7auUeYmc"><img src="https://img.shields.io/discord/901654795100749884?style=for-the-badge&logo=discord&logoColor=white&label=ol1v3&labelColor=36633c&color=393939" alt="ol1v3 Discord"></a>
<a href="https://github.com/txnimc/ModpackChangelogs"><img src="https://img.shields.io/static/v1?label=&message=Github&color=393939&labelColor=666666&style=for-the-badge&logo=Github&logoColor=white" alt="GitHub"></a>
<a href="https://www.curseforge.com/members/txni/projects"><img src="https://img.shields.io/static/v1?label=&message=CurseForge&color=393939&labelColor=fb594a&style=for-the-badge&logo=CurseForge&logoColor=white" alt="CurseForge"></a>
<a href="https://modrinth.com/user/Txni"><img src="https://img.shields.io/static/v1?label=&message=Modrinth&color=393939&labelColor=33de61&style=for-the-badge&logo=Modrinth&logoColor=white" alt="Modrinth"></a>
</p>

![](https://raw.githubusercontent.com/txnimc/ModpackChangelogs/master/docs/divider.png)

### Update popup

The first time a player starts the game after a new update is out, a popup shows its changelog, with a button to the pack's page. It only shows once per update.

![Update popup](https://raw.githubusercontent.com/txnimc/ModpackChangelogs/master/docs/popup.png)

### Changelog screen

A small Changelog button sits next to Options on the title screen. It opens every changelog of the pack, newest first, plus a Modpack Info page for things like how to update. Changelogs are written in Markdown, with pictures, links and colored emoji.

![Changelog screen](https://raw.githubusercontent.com/txnimc/ModpackChangelogs/master/docs/changelog.png)

### Update reminder

After that, a small notice in the corner reminds the player at each start until they update. Clicking it opens that update's changelog.

![Update reminder](https://raw.githubusercontent.com/txnimc/ModpackChangelogs/master/docs/title.png)

Dark mode is on by default, and the sun and moon button switches to a light theme:

![Light theme](https://raw.githubusercontent.com/txnimc/ModpackChangelogs/master/docs/light.png)

### For pack makers

Changelogs are read from a GitHub repository with a folder per pack: a `meta.json` listing the versions, and a `changelog.txt` for each. Everything is set in `config/modpackchangelogs-client.toml`: the repository, the pack's name and author, the installed version, and its CurseForge and Modrinth pages. It also reads Modpack Update Checker and Better Compatibility Checker configs, so packs already using those work without any changes. Changelogs are saved on disk, so the screen still works offline.

Keep in mind: this is a client side mod, and it requires TxniLib.
