#!/bin/sh
set -e

MAVEN_VERSION="3.9.6"
MAVEN_HOME="${HOME}/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}"

if command -v mvn >/dev/null 2>&1; then
    exec mvn "$@"
fi

if [ -x "${MAVEN_HOME}/bin/mvn" ]; then
    exec "${MAVEN_HOME}/bin/mvn" "$@"
fi

mkdir -p "${HOME}/.m2/wrapper/dists"
curl -fsSL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.tar.gz" | tar -xz -C "${HOME}/.m2/wrapper/dists"
exec "${MAVEN_HOME}/bin/mvn" "$@"