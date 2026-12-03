import assert from 'node:assert/strict';
import {execFileSync} from 'node:child_process';
import {test} from 'node:test';

const script = new URL('../actions/classify-changes/streams.sh', import.meta.url).pathname;

function matchesPlugin(path) {
    return execFileSync('bash', ['-c', `source "$0"; if affects_plugin "$1"; then printf plugin; fi`, script, path])
        .toString().trim();
}

const expected = {
    'plugin/src/main/java/net/aerulion/taerra/bootstrap/Taerra.java': 'plugin',
    'plugin/src/main/resources/web/app.js': 'plugin',
    'api/build.gradle.kts': 'plugin',
    'tools/mcdata/pyproject.toml': 'plugin',
    '.githooks/commit-msg': 'plugin',
    'gradle/libs.versions.toml': 'plugin',
    'build-logic/src/main/kotlin/taerra.java-conventions.gradle.kts': 'plugin',
    'settings.gradle.kts': 'plugin',
    'gradlew': 'plugin',
    'plugin/src/main/resources/web/images/icon.svg': 'plugin',
    'plugin/src/main/resources/web/fonts/QuinqueFive-Regular.woff2': 'plugin',
    'plugin/src/main/resources/web/favicon.ico': 'plugin',
    'site/src/data/taerra.ts': '',
    'mod/build.gradle.kts': '',
    'branding/generate.py': '',
    '.github/workflows/release.yml': '',
    '.github/actions/classify-changes/streams.sh': '',
    'README.md': '',
    'plugin/README.md': ''
};

for (const [path, want] of Object.entries(expected)) {
    test(`${path} is ${want || 'excluded'}`, () => assert.equal(matchesPlugin(path), want));
}
