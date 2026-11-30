# Local gallery assets

The 24 JPG files in this directory are local demo assets used for the personal Tuyun Think Tank test environment. They were downloaded from Lorem Picsum (`https://picsum.photos`) so the gallery can render without depending on the original Tencent COS bucket.

The MySQL `picture.url` and `picture.thumbnailUrl` fields map stable asset IDs to these local paths (`/gallery/01.jpg` through `/gallery/24.jpg`). Replace this directory and remap the database URLs when production asset storage is available.