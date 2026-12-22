#!/usr/bin/env bash
# Prints the version the next release should use.
#
#   next-version.sh            -> automatic: the next patch after the newest vX.Y.Z tag,
#                                 or the pom.xml version if that is higher (or there are no tags yet)
#   next-version.sh 2.0.0      -> that exact version (validated)
#
# To start a new minor/major line, raise <version> in pom.xml (e.g. to 1.1.0 or 2.0.0);
# automatic releases continue from there.
set -euo pipefail

semver='^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$'

if [ "${1:-}" != "" ]; then
  version="${1#v}"
  if ! [[ "$version" =~ $semver ]]; then
    echo "'$version' is not a version like 1.2.0 or 1.3.0-beta.1" >&2
    exit 1
  fi
  echo "$version"
  exit 0
fi

base=$(python3 -c '
import sys, xml.etree.ElementTree as ET
ns = {"m": "http://maven.apache.org/POM/4.0.0"}
print(ET.parse(sys.argv[1]).getroot().find("m:version", ns).text.strip())
' "${POM:-pom.xml}")
base="${base%-SNAPSHOT}"
if ! [[ "$base" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "pom.xml version '$base' must look like 1.2.0" >&2
  exit 1
fi

latest=$(git tag -l 'v[0-9]*' | sed 's/^v//' | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' | sort -V | tail -n 1 || true)

if [ -z "$latest" ]; then
  echo "$base"
  exit 0
fi

IFS=. read -r major minor patch <<< "$latest"
bumped="$major.$minor.$((patch + 1))"

# Use the pom version when someone raised it past the newest release.
highest=$(printf '%s\n%s\n' "$bumped" "$base" | sort -V | tail -n 1)
echo "$highest"
