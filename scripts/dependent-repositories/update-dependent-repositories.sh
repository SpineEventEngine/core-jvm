#!/bin/bash

# Copyright 2026 CodeMatters, Lda.
#
# Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
# except in compliance with the License. You may obtain a copy of the License at
#
# https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software distributed under
# the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
# either express or implied. See the License for the specific language governing permissions
# and limitations under the License.

#
# Update the core library dependency version in the multiple repositories.
#
# This script accepts a single command line argument - "gitAuthorizationToken".
# Such token can be generated in the "Settings/Developer settings/Personal access tokens" page on the GitHub website.
# It allows to perform all requests to the GitHub API on behalf of the token owner.
#
# To store such token for the usage in the ".travis.yml" file, call 'travis encrypt GITHUB_TOKEN=*your token*'.
# Then copy-paste the result in the "env: global" section of the ".travis.yml" in place of the old encrypted token.
# The decrypted version of the token will be available in the GITHUB_TOKEN environment variable during the build.

function main() {
    local gitAuthorizationToken="$1"

    chmod +x ./scripts/dependent-repositories/gae-update-core-version.sh
    ./scripts/dependent-repositories/gae-update-core-version.sh \
        "${gitAuthorizationToken}"

    chmod +x ./scripts/dependent-repositories/jdbc-update-core-version.sh
    ./scripts/dependent-repositories/jdbc-update-core-version.sh \
        "${gitAuthorizationToken}"
}

main "$@"
