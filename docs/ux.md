# Kijkkast: UX design

Kijkkast is an Android TV client for a Jellyfin server at home, used by parents and young children.

## Who and what

- A parent and young children who cannot read yet, on an Android TV with a D-pad remote, 3 m away.
- The library is a folder tree, not a film catalogue: a handful of top-level folders, up to 4 levels deep, a few thousand videos, sometimes hundreds in one folder. Names carry a number when order matters ("07. ..."). Nearly all artwork is 16:9. The library has no subtitles or alternative audio tracks, so the player has no menu for them.
- All interface text is Dutch.

## What the user asked for (requirements)

1. Autoplay: continue with the next episode when one ends.
2. Repeat.
3. Shuffle.
4. Tiles that behave like Netflix and other large services.
5. Also a simple list with small thumbnails, in order.
6. Sorting, searching and folder navigation that show the hierarchy, like the column view of Apple Finder: top-level folders in the left column, stepping right goes deeper. Thumbnails stay visible so children recognise things quickly.
7. A "Tv" mode like old-fashioned television: the app decides what plays. Several channels, programmes can be allowed or blocked per channel, sensible channels by default. Programmes alternate, but the episodes of one programme always continue in order.

8. Never recommend anything. What follows a video comes from the folder or the channel that was opened, never from a guess about what is related. Jellyfin once suggested a horror film after a toddler programme.
9. Never show artwork that does not belong to the video.

## Rules for every screen

- Artwork is the owner's own image or a picture from the video itself. Posters and series images that Jellyfin downloaded after matching a name online are ignored: the app takes a frame from the video instead, also when there is no image at all. A folder with such a poster inside shows one of its videos.
- Exactly one thing has focus and it is always clearly visible: white row or white outline.
- Lists do not wrap. Holding a direction scrolls faster; the position ("14 van 40") is shown for the list that has focus.
- OK does the obvious thing, holding OK (0.6 s) opens a menu and never also triggers OK. The menu key does the same.
- Back goes up one level: player, folder, Start, top of Start. Leaving the app takes a second Back after a hint.
- Key hints describe the part of the screen that has focus. While the tabs have focus the hint is next to them, on every screen. Without items, or while loading, the tabs or buttons get the focus.
- Leaving with Home or standby while something plays, and coming back within four hours, shows the same video or channel again at the same point, paused: OK continues, Back goes to the list. This also works when the television closed the app meanwhile. Later the app opens as usual, with the video first in Verder kijken.
- Going up from the first row reaches the buttons, then the tabs. A held key stops at that border.

## Start

The app opens here. Tabs: Start, Tv, Mappen, Zoeken, Instellingen.
The top shows artwork, name, path and length of the focused tile. Below it rows of equal 16:9 tiles with the name underneath. The focused tile stays at a fixed left anchor.
Under that it says what OK and holding OK do; for a folder: play or shuffle everything in it.
Holding OK on a tile opens the same menu as in Mappen; on a channel it offers watching and editing channels. Videos on Start and in Zoeken also offer opening their folder.
Rows: Verder kijken, Mijn mappen, Tv-zenders, Laatst bekeken mappen, Nieuw toegevoegd, then one row per top-level folder. A child can get from here to a video by picture alone.

## Mappen

Finder-like columns: thumbnail, name in at most two lines, and a chevron with the number of videos or a length. Focus on a folder shows its contents in the next column. Right enters, Left leaves, every folder remembers its position. The last column shows a large picture and details of the focused video; it is information only. OK on a video plays it at once, or continues where it stopped.
Buttons above: Alles afspelen, Shuffle, sort order (Op volgorde, Nieuwste, Kortste, Langste) and view (Kolommen, Lijst, Tegels). The chosen order and view are remembered.
The buttons act on the opened folder, because moving up to them changes the focused item. The focused folder itself, at any level including the top one, is played or shuffled with all its subfolders by holding OK; the key hint says so and the menu shows the number of videos. On a video: play, and from the start when it was already started. Both offer "Naar de knoppen bovenaan", for long lists.
Opened from Start or Zoeken, Back returns there.

## Zoeken

Letter grid on the left, results on the right while typing, folders first, every result with its path. Shows at most 60 results. Speech input when the TV supports it. Digits on the remote type digits.

## Speler

Plays the folder as a queue in the visible order. Nothing is shown over the picture until a key is pressed.
Left and Right seek 10 s, faster when held. OK pauses and shows the controls. Down shows the controls, Up the queue. Next, previous, play/pause, fast forward and rewind keys work.
Controls: previous, play/pause, next, shuffle, repeat (uit, alles, deze), automatisch doorspelen, queue. Shuffle and repeat belong to the current queue; automatisch doorspelen is a remembered setting. Repeat wins over automatisch doorspelen being off.
In the last 15 s (a quarter of the length for short videos) a "Hierna" card announces the next video. Back hides the card. OK keeps meaning pause.
Leaving the player returns to where it was opened, with the last played video focused. From Start that works when the video is in the same row; Mappen opens the folder of the video.
A video that will not play directly is converted by the server. When that fails too, the app says so, and whether the next video starts or it goes back; OK tries again and cancels that. When the server cannot be reached, the app stays on the video and OK tries again. While something plays no still is made from another video, so the picture keeps running smoothly; the queue then shows an icon for a video without an image that was not seen in the lists yet. The screen stays on while something plays; during a pause or an error the television may start its own screensaver.

## Tv

Opening Tv continues on the last channel, in the programme that was on. Up and Down change channel, digits pick one (two digits from ten channels on, OK confirms at once, any other key cancels), Left shows the channel list, OK pauses, Back stops. A banner shows number, channel, programme and what is next, and stays until the picture is there.
A channel never repeats a programme that was on recently. Every programme has one position shared by all channels, so episodes always continue in order and restart after the last one. Coming back to a channel continues where it was, unless another channel has aired a later episode of that programme meanwhile. This order is the same on every channel, also when a channel leaves out long episodes. An episode counts only once its picture is there, so zapping past a channel or a server that is away does not use one up. Watching here does not change "Verder kijken".
When the server cannot be reached nothing is skipped: the app says so and OK tries again. A single broken video is passed by; after four in a row the channel says it does not work, and OK starts again from where the channel was. Without any channel the screen says so and leads to Tv-zenders.
Channel 1 by default is "Kindertv": everything suitable for children, mixed. Narrower children's channels follow.
Holding OK: next programme, take this programme off this channel, edit channels.
Instellingen → Tv-zenders: choose programmes per channel (chosen ones first), add, rename, turn off or remove channels, or restore the default ones at the bottom of the list, which also works without any channel. Removing and restoring ask for confirmation. A checkmark means the programme really airs there. A programme that is too long for a channel airs only when chosen by hand. Channels without programmes get no number.

## Instellingen

Tv-zenders, automatisch doorspelen, pincode, refresh library, log out. With a pincode, settings and the Tv menu are closed to children. A new pincode is entered twice. Leaving the app closes Instellingen again.

## Login

Large Quick Connect code for the prefilled server address. Or another address, or name and password.
