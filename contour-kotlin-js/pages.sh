#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p ../docs
for file in index.html app.css contour.js car0.jpg car1.jpg forum-cyrillic.woff2 forum-latin.woff2 wordmark.svg OFL.txt; do
  cp "public/$file" "../docs/$file"
done
touch ../docs/.nojekyll
