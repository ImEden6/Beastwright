# Changelog

## 1.0.2 (2026-12-29)

- Bosses now use one pixel size across their whole body, close to the size of normal block pixels. The Steering Wheel, Map Table, Lookout Spyglass and Reward Vault do too.
- The Orrery Leviathan's eyes are easier to see, and the Kintsugi Serpent has a proper snake head. In its second stage you can follow the gold cracks down its body.
- Resource packs that repaint a boss have to be redone, because the texture layouts changed.
- Fixed gaps around the Conservatory Stag's side windows. You could look straight into its body.
- Fixed the Prima Marionette's lace and the Belfry Colossus's banners flickering.

## 1.0.1 (2026-12-27)

- The NeoForge version only loads on Minecraft 1.21.1 now, same as the Fabric one. It used to accept anything below 1.22.
- Fixed bosses stopping by themselves while you steer them from inside. They could walk onto land that hadn't loaded yet and vanish for a moment, mostly on slow servers. Now they wait for it to load.
- Fixed the server freezing for a moment when you leave a boss's room. It was loading land far away that nobody had asked for.
- Fixed the bosses' particles never showing on Fabric.
