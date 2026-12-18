# setup-clojure

A complete source, test, and build-tooling port of [DeLaGuardo/setup-clojure](https://github.com/DeLaGuardo/setup-clojure) to [Squint ClojureScript](https://github.com/squint-cljs/squint), based on upstream commit `904f30e4c15ed93873427f018aac3de830a2f04a`. Retains the upstream MIT license, action inputs, installer behavior and tool cache namespace.

## Build and development

Requires Node.js 24 and npm. No Java, JVM ClojureScript compiler, TypeScript compiler or TypeScript source is needed to build this action. All handwritten implementation, test, and build/release script code is Squint. The only direct development dependencies are `squint-cljs` (compiler), `vitest` (tests and mocks), and `esbuild` (bundle). The original Actions Toolkit runtime dependencies are unchanged.

```sh
npm ci
npm test             # Compile implementation and tests; run Vitest
npm run build        # Compile and bundle the action with esbuild
npm run release      # Run tests, then package the action
npm run check:bundle # Check the compiled action starts correctly
```

- `src/`: production code in Squint ClojureScript.
- `lib/`: generated ES modules (ignored by Git).
- `dist/`: self-contained JavaScript action bundle and its assets. **Commit every file from this directory** when releasing a new version.
- `test/`: all 137 test cases written in Squint, using Vitest module mocking.
- `scripts/`: Squint build, bundle test and release tag maintenance scripts.
- `test-lib/` and `build-lib/`: generated JavaScript (ignored by Git).
- `action.yml`: existing Node 24 action entry point and input contract.
- `.github/workflows/`: existing installation smoke workflows plus the updated compile/test/bundle check.

## Using this port

Copy these files into your own GitHub repository (or replace the files in a fork), remove the obsolete upstream TypeScript source, TypeScript test files and Jest/ESLint/Prettier configuration files, commit the source and rebuilt `dist/`, and reference your repository:

```yaml
- uses: jeroenvandijk/setup-clojure@main
  with:
    cli: latest
    bb: latest
```

The example repository name is a placeholder. No Marketplace registration is needed. Java-based tools still require a suitable Java installation in the consuming workflow.

## Migration decisions

Production logic is kept in one Squint module per upstream module; the small `releases.cljs` helper consolidates HTTP release metadata, archive selection and caching. Public function names and tool identifiers stay compatible. The legacy POSIX asset detection is deliberately retained for compatibility. The original source includes the same GitHub/Codeberg authentication separation, Windows installers, cache restore/save, deprecated input fallback and platform handling.

The tests are written in Squint and retain the upstream mock assertions via Vitest. Squint emits the ESM tests and code; esbuild packages the runtime into CommonJS at `dist/index.cjs`. Build and release scripts are Squint as well. npm configuration and GitHub workflow metadata remain JSON and YAML, respectively. There is no handwritten JavaScript or TypeScript and no ncc dependency. The major-tag maintenance script validates full x.y.z tags before updating the lightweight major tag.

Installation instructions and usage details from the upstream project follow below. Some examples continue to reference the upstream action; replace those references with your own repository to test this port.

---

# setup-clojure

This action sets up Clojure tools environment for using in GitHub Actions.

* [Clojure CLI](https://clojure.org/guides/deps_and_cli)
* [leiningen](https://leiningen.org/)
* [boot-clj](https://boot-clj.github.io/)
* [babashka](https://babashka.org/)
* [clj-kondo](https://github.com/clj-kondo/clj-kondo)
* [cljfmt](https://github.com/weavejester/cljfmt)
* [cljstyle](https://github.com/greglook/cljstyle)
* [deps.clj](https://github.com/borkdude/deps.clj)
* [zprint](https://github.com/kkinnear/zprint)

All three major tools (Clojure CLI, leiningen and boot-clj) available for MacOS, Ubuntu and Windows based runners. Please look at [Smoke Test Workflow file](https://github.com/DeLaGuardo/setup-clojure/blob/main/.github/workflows/smoke-tests.yml) for compatibility matrix.

# Usage

Here is a snippet for your workflow file:

```yaml
name: Example workflow

on: [push]

jobs:

  clojure:

    strategy:
      matrix:
        os: [ubuntu-latest, macOS-latest, windows-latest]

    runs-on: ${{ matrix.os }}

    steps:
      - name: Checkout
        uses: actions/checkout@v3

      # It is important to install java before installing clojure tools which needs java
      # exclusions: babashka, clj-kondo and cljstyle
      - name: Prepare java
        uses: actions/setup-java@v3
        with:
          distribution: 'zulu'
          java-version: '8'

      - name: Install clojure tools
        uses: DeLaGuardo/setup-clojure@13.7
        with:
          # Install just one or all simultaneously
          # The value must indicate a particular version of the tool, or use 'latest'
          # to always provision the latest version
          cli: 1.10.1.693              # Clojure CLI based on tools.deps
          lein: 2.9.1                  # Leiningen
          boot: 2.8.3                  # Boot.clj
          bb: 0.7.8                    # Babashka
          clj-kondo: 2022.05.31        # Clj-kondo
          cljfmt: 0.10.2               # cljfmt
          cljstyle: 0.16.626           # cljstyle
          zprint: 1.2.3                # zprint
          
      # Optional step:
      - name: Cache clojure dependencies
        uses: actions/cache@v3
        with:
          path: |
            ~/.m2/repository
            ~/.gitlibs
            ~/.deps.clj
            .cpcache
          # List all files containing dependencies:
          key: cljdeps-${{ hashFiles('deps.edn') }}
          # key: cljdeps-${{ hashFiles('deps.edn', 'bb.edn') }}
          # key: cljdeps-${{ hashFiles('project.clj') }}
          # key: cljdeps-${{ hashFiles('build.boot') }}
          restore-keys: cljdeps-

      - name: Execute clojure code
        run: clojure -e "(+ 1 1)"
        
      - name: Get leiningen version
        run: lein -v
        
      - name: Get boot version
        run: boot -V

      - name: Get babashka version
        run: bb --version

      - name: Get clj-kondo version
        run: clj-kondo --version

      - name: Get cljfmt version
        run: cljfmt --version

      - name: Get cljstyle version
        # cljstyle is not yet available for windows and mac os
        if: ${{ matrix.os == 'ubuntu-latest' }}
        run: cljstyle version

      - name: Get zprint version
        run: zprint --version
```

On Linux amd64 the action installs the dynamic babashka build on glibc and the static build on musl.

For Leiningen 2.13.0 and newer the `lein` launcher scripts are downloaded from [Codeberg](https://codeberg.org/leiningen/leiningen), where Leiningen is now developed; the JAR still comes from GitHub releases. If these downloads get rate limited, pass a Codeberg API token as the optional `codeberg-token` input. The GitHub token is never sent to Codeberg.

For more application cases please check [Smoke Test Workflow file](https://github.com/DeLaGuardo/setup-clojure/blob/main/.github/workflows/smoke-tests.yml)

# Versioning

You can reference this action using either:

- **Full version** (e.g., `DeLaGuardo/setup-clojure@13.7.0`) - pins to a specific release
- **Major version** (e.g., `DeLaGuardo/setup-clojure@13`) - automatically receives all minor and patch updates within that major version

Using the major version tag is recommended for most users, as it ensures you receive bug fixes and new features without breaking changes.

# License

The scripts and documentation in this project are released under the [MIT License](LICENSE)
