# Local gallery assets

The 44 JPG files in this directory are local demo assets used for the personal Tuyun Think Tank test environment. They were downloaded from Lorem Picsum (`https://picsum.photos`) so the gallery can render without depending on the original Tencent COS bucket.

The MySQL `picture.url` and `picture.thumbnailUrl` fields map stable asset IDs to these local paths (`/gallery/01.jpg` through `/gallery/44.jpg`). Replace this directory and remap the database URLs when production asset storage is available.

## Curated expansion images

Files `25.jpg` through `44.jpg` were also downloaded from Lorem Picsum for the personal Tuyun test gallery. They use the following stable Picsum IDs:

```text
25=1015  26=1016  27=1018  28=1019  29=1020
30=1021  31=1022  32=1024  33=1025  34=1035
35=1036  36=1039  37=1040  38=1041  39=1042
40=1043  41=1044  42=1047  43=1048  44=1049
```

## QA theme replacements

The qa-themes files are curated copies of the real gallery photographs above, used to test color, subject, graph and duplicate-result behavior. Each theme group contains visually different images; the original synthetic placeholder files were removed.
