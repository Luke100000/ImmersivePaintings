# 0.6.14

* Fixed uploading remaining broken after an unsuccessful one
* Fixed crash when leaving a world while uploading
* Fixed crashes after a failed image load or upload
* Fixed images sometimes not loading in singleplayer
* Fixed uploads sometimes being applied to the wrong painting
* Fixed Joy of Painting canvases not working on servers
* Fixed held items being used when clicking on a painting
* Fixed paintings not being overwritable when the image limit is reached
* Fixed crash with several thousand paintings
* Fixed config not being created if the config folder is missing
* Fixed another memory leak
* Fixed some screenshots not being selectable
* Fixed search being case-sensitive
* Fixed paintings with non-latin names overwriting each other
* Fixed missing permission checks when modifying paintings
* Fixed broken slider labels in some languages
* Fixed Forge ignoring the configured packet rate
* Fixed malformed datapack paintings breaking the whole datapack reload
* Fixed a security issue with manipulated painting data
* Show error message on invalid URLs
* Support larger and glass Joy of Painting canvases

# 0.6.13

* Fixed memory leak

# 0.6.12

* Fixed pixel art import issues
* Fixed client desync on some painting placements
* Show error message on invalid images

# 0.6.11

* Fixed incompat with BetsyRoss

# 0.6.10

* Fixed crash introduced in 0.6.9

# 0.6.9

* Fixed a crash on weird URLs on Windows
* Fixed maxPaintingResolution lower than 32

# 0.6.8

* Ops can now bypass the hidden flag

# 0.6.7

* fixed visibility of hidden paintings

# 0.6.6

* Max and Low res limits are now synced to the client
* Fixed a crash when exceeding the user limit
* Adventure mode now prevents changing paintings
* Added configurable permission level for uploading

# 0.6.5

* Fixed networking related crashes

# 0.6.4

* Fixed orientation of ceiling paintings being off

# 0.6.3

* Switched to PacketByteBuf serializer

# 0.6.2

* Synced translations and retired 1.18.2

# 0.6.1

* Block picking now gives the correct item
* Items on ceilings no longer glitch into the block when dropped

# 0.6.0

* Added glow graffiti

# 0.5.1

* Fixed issue with the cache and exception spam

# 0.5.0

* Added graffiti, transparent paintings without canvas
* Fixed typos
* Resizing the window no longer resets the editor screen
* Fixed networking issues
* Fixed exception spam
* Fixed excessive CPU usage in editor
* Fixed black line
* Fixed some editor pixelator artifacts

# 0.4.4

* Fixed translations

# 0.4.3

* Ported to stupid 1.19.3
* Synced translations from Crowdin

# 0.4.3

* Switched to PacketByteBuf serializer

# 0.4.2

* Fixed bugs introduced by 4.4.1 causing play paintings to not being synced
* OPs can always see player paintings
* Fixed admin delete gui being empty on 1.18.2 and 1.19.2

# 0.4.1

* Fixed a crash (thanks Thaums!)
* In 1.18.2 and 1.19.2 now uses Glow Ink Sac instead of Glowstone Dust for glowing paintings

# 0.4.0

* Added glowing paintings
* Added config to hide other players paintings
* Added permissions for server ops to delete other paintings
* Added option to hide a specific image from other players
* You can now place floor and wall paintings within the same block

# 0.3.1

* Fixed crash on Turkish system locale

# 0.3.0

* Improved networking performance, images up- and download now faster
* Paintings can now be put on the floor and ceiling
* Added Vietnamese (thanks baooduy)
* Added German
* Fixed crashes when joining a Paper/Bukkit server using Fabric
* Max resolution has been increased to 256, configurable
* Removed two broken images
* Fixed various issues

# 0.2.0

* Fixed server crashes
* Added compatibility for Joy of Painting

# 0.1.7

* Fixed image moving by a block
* Fixed resolution issue on certain FOVs

# 0.1.6

* Fixed wrong location for paintings on Forge
* Fixed a crash in editor

# 0.1.5

* Fixed crash on URLs (this time for real)

# 0.1.4

* Fixed crash on URLs
* Added Simplified Chinese translation
* Added Korean translation

# 0.1.3

* Ported to 1.19
* Ported to 1.16.5
* Fixed missing config on some servers
* Fixed issue when using different Java versions for server and client

# 0.1.2

* Fixed crash when supplying invalid images
* Fixed GIFs and some PNGs
* Offloaded screenshot loading and image processing to a thread
* Fixed missing translation

# 0.1.1

* Fixed crash on 32 KB payloads

* # 0.1.0

* Initial release