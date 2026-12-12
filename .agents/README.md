# Codex skills for MusicWallpaper

Codex discovers these skills from [skills/](skills/) when it opens the repository.
For example, ask it to review the settings screen with `$ui-ux-pro-max` or
investigate a wallpaper preview bug with `$systematic-debugging`.

## Sources

- [UI UX Pro Max v2.15.0](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill/tree/a38d04c3d5c298c851dbe5e6ee1965ee3de42cb5) · [MIT license](licenses/ui-ux-pro-max.txt).
  Generated in an empty directory with `npx ui-ux-pro-max-cli@2.15.0 init --ai codex --offline`.
  Only `ui-ux-pro-max/SKILL.md`, `data/` and `scripts/*.py` are included.
  The search uses Python 3 and local data.
- [Superpowers v7.1.0](https://github.com/obra/superpowers/tree/522986dabe61efd8bee711a6ffe30df679cf6195/skills) · [MIT license](licenses/superpowers.txt).
  The other 15 directories come from its `skills/` tree. References such as
  `superpowers:writing-plans` refer to the sibling skill `writing-plans`.
  The optional brainstorming visual companion loads a remote logo by default.
  Set `SUPERPOWERS_DISABLE_TELEMETRY=1` before starting it to keep the page local.

## Check the installation

Run these commands from the repository root.

```sh
python3 .agents/skills/ui-ux-pro-max/scripts/validate_data.py
python3 .agents/skills/ui-ux-pro-max/scripts/search.py "Android touch target" --domain web -n 1
.agents/skills/subagent-driven-development/scripts/sdd-repo --with-commit
```
