# Changelog

## [1.3.0](https://github.com/coolbeatz71/tokooos-backend/compare/v1.2.0...v1.3.0) (2026-12-31)


### Features

* build the shared presentation tier ([d60ac12](https://github.com/coolbeatz71/tokooos-backend/commit/d60ac12ad792349c94502b8f944abe224dcabfb4))

## [1.2.0](https://github.com/coolbeatz71/tokooos-backend/compare/v1.1.0...v1.2.0) (2026-12-23)


### Features

* build the shared infrastructure tier ([b90a28f](https://github.com/coolbeatz71/tokooos-backend/commit/b90a28fca4fc8be85ec797864e68f2e4eab47d4d))

## [1.1.0](https://github.com/coolbeatz71/tokooos-backend/compare/v1.0.0...v1.1.0) (2026-12-18)


### Features

* **shared:** build the kernel, domain and application tiers ([53e6079](https://github.com/coolbeatz71/tokooos-backend/commit/53e607905eb685bd409332f41980b8b15c69bf22))

## 1.0.0 (2026-12-13)


### Features

* **agent:** add a command that audits list queries ([257fcbc](https://github.com/coolbeatz71/tokooos-backend/commit/257fcbc0f71ca13fe93ffb4259e7cf535831d628))
* **agent:** add a command that creates a module ([0854b36](https://github.com/coolbeatz71/tokooos-backend/commit/0854b36ea423ce7e8e529ebf243591f6f83da401))
* **agent:** add a command that reviews and marks a spec done ([fc19412](https://github.com/coolbeatz71/tokooos-backend/commit/fc19412a75fae674b461ddd7f452c817d761e4e5))
* **agent:** add a command that scaffolds a vertical slice ([293d334](https://github.com/coolbeatz71/tokooos-backend/commit/293d334f6790d11f6694c17e390471e124ae63d5))
* **agent:** add a command that verifies the boundaries ([2b3e622](https://github.com/coolbeatz71/tokooos-backend/commit/2b3e622e139d5f5e9479e61e306188d95bb108c7))
* **agent:** add a skill for adding a graphql operation ([d23f930](https://github.com/coolbeatz71/tokooos-backend/commit/d23f930883a7db8faee371e8a42842db84bde90a))
* **agent:** add a skill for events between modules ([d1a9d7c](https://github.com/coolbeatz71/tokooos-backend/commit/d1a9d7c9320b77dde6899836faae32d493700c19))
* **agent:** add a skill for writing a migration ([005a512](https://github.com/coolbeatz71/tokooos-backend/commit/005a512900b44cada52e0c191a2e2ebd83424eef))
* **agent:** add an auditor for credentials and authorisation ([7a5b66a](https://github.com/coolbeatz71/tokooos-backend/commit/7a5b66a1cbcff670432e8ce9857fa5c6c32a78f4))
* **agent:** add an auditor for module and layer boundaries ([646427b](https://github.com/coolbeatz71/tokooos-backend/commit/646427bd06968d89fde171b3247dd8b012a98e81))
* **agent:** add an auditor that separates dead code from untested ([04f4684](https://github.com/coolbeatz71/tokooos-backend/commit/04f46849fa2b6442ce30bca3d21564b18a0132c8))
* **agent:** add the commit skill that feeds the changelog ([be74468](https://github.com/coolbeatz71/tokooos-backend/commit/be74468cd058b0a84b3e97e1b0df287dac59cdf9))
* **agent:** add the reviewer that runs the gates and marks done ([019761c](https://github.com/coolbeatz71/tokooos-backend/commit/019761c33d6882b0e7a3dc715a7de671403875ed))
* **agent:** block pushes, secrets and bad branch names ([4df533c](https://github.com/coolbeatz71/tokooos-backend/commit/4df533cae6477495d6e18b866a97c715b81d0d85))
* **agent:** flag style and comment faults as files are written ([6ab4e8a](https://github.com/coolbeatz71/tokooos-backend/commit/6ab4e8a0dee4ed24b7ea8f7103c76f934b6712ca))
* **config:** add the application port to the template ([0781296](https://github.com/coolbeatz71/tokooos-backend/commit/07812968969239f051391aa6864ce82870f5ae44))
* **config:** add the template a fresh clone copies ([8374224](https://github.com/coolbeatz71/tokooos-backend/commit/83742243bc19b7b7ee60169ee49cc254c23048f8))
* **database:** create the event publication registry: ([2f6f43b](https://github.com/coolbeatz71/tokooos-backend/commit/2f6f43bb0709be6a1d7032ed582b073b9805f539))
* **docker:** add the local database and cache ([1b1ab4e](https://github.com/coolbeatz71/tokooos-backend/commit/1b1ab4e33ba5508034eee97b6a4794883b1944f0))
* **docker:** build the runtime image: ([d1a3af0](https://github.com/coolbeatz71/tokooos-backend/commit/d1a3af080202cbc25cd59833f285b30d413bed89))
* **git:** check spelling before a commit is written ([d72099f](https://github.com/coolbeatz71/tokooos-backend/commit/d72099f3db6489af80e61522fc82c6843dcd7cc4))
* **git:** format staged java before it becomes a commit ([8a32a26](https://github.com/coolbeatz71/tokooos-backend/commit/8a32a26f6cebe4440412c64a62afcbb1d225875d))
* **git:** refuse a push to a protected or badly named branch ([8c8c08a](https://github.com/coolbeatz71/tokooos-backend/commit/8c8c08a83d093a81a6e086593ddfcf30b9fb26bb))
* **git:** report what the pre-push hook decided ([f5d1d40](https://github.com/coolbeatz71/tokooos-backend/commit/f5d1d40d95a92dc2db6255978efaf6bde9a2afc3))
* **scripts:** block only the crap breaches a change introduced ([e1d4b1a](https://github.com/coolbeatz71/tokooos-backend/commit/e1d4b1a40dd889a46b2482860b067234ab6cced4))
* **scripts:** install the git hooks for a fresh clone ([8192354](https://github.com/coolbeatz71/tokooos-backend/commit/819235433132281d24576526ce815db621726995))
* **scripts:** read back the analyser findings from the last run ([5a751ec](https://github.com/coolbeatz71/tokooos-backend/commit/5a751ec61a14e253c17b4087a81c7f1d5e8e5a4b))
* **scripts:** reject a branch name that breaks the pattern ([dfffe3f](https://github.com/coolbeatz71/tokooos-backend/commit/dfffe3f3bd1210147f561a5990e2977c4a7a906b))
* **scripts:** report crap breaches on the pull request ([0b124da](https://github.com/coolbeatz71/tokooos-backend/commit/0b124dadf03add41628f305df1ed7e0a5234fd7e))
* **scripts:** run format, crap and dependency checks locally ([416a110](https://github.com/coolbeatz71/tokooos-backend/commit/416a11005ef21a5dcf80bef35337fb3fff614890))
* **scripts:** stop a commit that fails the local gate ([1a50506](https://github.com/coolbeatz71/tokooos-backend/commit/1a50506c67a0c06ab8f48d1dfc4094b7b86a6abd))
* **spell:** add the dictionary this repository checks against ([c6cb637](https://github.com/coolbeatz71/tokooos-backend/commit/c6cb637f5f9b88e7d967993be1f8e7a08ceb4223))


### Bug Fixes

* **agent:** check comment length in every file, not only java ([4879cbe](https://github.com/coolbeatz71/tokooos-backend/commit/4879cbee73d2547810b00de56d005a8d3935fb0d))
* **agent:** find javadoc past the annotations above a type: ([14db409](https://github.com/coolbeatz71/tokooos-backend/commit/14db4092920f06e4aaf78da16e3ea68d8dcc52ba))
* **config:** correct the jackson date setting for the new major: ([70a3c01](https://github.com/coolbeatz71/tokooos-backend/commit/70a3c017f7ee940a3813dab4079d42a17cb9cbd6))
* **config:** require the datasource credentials to be supplied ([fbd5be3](https://github.com/coolbeatz71/tokooos-backend/commit/fbd5be3e5beab5d1a48a473e17263057f5f409ad))
* **docker:** read the database credentials from the environment: ([8a2a10f](https://github.com/coolbeatz71/tokooos-backend/commit/8a2a10ff80ebedf604d1306b554585d7a4e08f69))
* **format:** leave javadoc paragraphs as the author wrote them ([733cfb6](https://github.com/coolbeatz71/tokooos-backend/commit/733cfb636468c7e87dc55fa18654e11ad5fdde07))
* **format:** stop the formatter reflowing javadoc lines: ([256c133](https://github.com/coolbeatz71/tokooos-backend/commit/256c13339d33936610939e4f4133ca9dc85ebf11))
* **git:** let the spellcheck pass when every staged file is ignored ([456c50c](https://github.com/coolbeatz71/tokooos-backend/commit/456c50c8826370a1f26d8fe72e2e8745c22d6e13))
