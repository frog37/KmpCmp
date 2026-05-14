#!/bin/bash
FILE="gradle/libs.versions.toml"

# Extract everything up to [plugins] (excluding plugins)
awk '/^\[plugins\]/{exit} {print}' $FILE > temp.toml

# Append the new versions
echo 'ksp = "2.0.20-1.0.25"' >> temp.toml
echo 'room = "2.7.0-alpha11"' >> temp.toml
echo 'sqlite = "2.5.0-alpha11"' >> temp.toml

# Append [plugins]
echo '[plugins]' >> temp.toml
# Extract everything from [plugins] to the end, but excluding the manually appended messy part
awk '/^\[plugins\]/,/^ksp = "2.0.20-1.0.25"/{ if ($0 !~ /^ksp = "2.0.20-1.0.25"/) print }' $FILE | grep -v '\[plugins\]' >> temp.toml

# Now format the libraries and plugins properly inline
sed -i '' 's/^\[libraries\]/\[libraries\]\nandroidx-room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }\nandroidx-room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }\nandroidx-sqlite-bundled = { module = "androidx.sqlite:sqlite-bundled", version.ref = "sqlite" }/g' temp.toml

echo 'ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }' >> temp.toml
echo 'room = { id = "androidx.room", version.ref = "room" }' >> temp.toml

mv temp.toml $FILE
