# Changelog

## 1.0.1 (2026-12-27)

- The NeoForge version only loads on Minecraft 1.21.1 now, same as the Fabric one. It used to accept anything below 1.22.
- Fixed bosses stopping by themselves while you steer them from inside. They could walk onto land that hadn't loaded yet and vanish for a moment, mostly on slow servers. Now they wait for it to load.
- Fixed the server freezing for a moment when you leave a boss's room. It was loading land far away that nobody had asked for.
- Fixed the bosses' particles never showing on Fabric.
