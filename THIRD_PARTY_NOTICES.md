# Third-Party Notices

This plugin includes vendored Java source files from **Material Color Utilities**:

- **Project:** [material-foundation/material-color-utilities](https://github.com/material-foundation/material-color-utilities)
- **Copyright:** Copyright 2021-2025 Google LLC
- **License:** [Apache License, Version 2.0](LICENSE-APACHE-2.0) (https://www.apache.org/licenses/LICENSE-2.0)
- **Upstream Commit:** `e7dd2e6b54aa20d9a820aa11598a020e04ff9aa1`
- **Included Location:** `src/main/java/io/jenkins/plugins/theme/materialyou/mcu/`
- **Modifications:** Mechanical package relocation from top-level packages (`blend`, `contrast`, `dislike`, `dynamiccolor`, `hct`, `palettes`, `scheme`, `temperature`, `utils`) to `io.jenkins.plugins.theme.materialyou.mcu.*`, replacement of AndroidX nullability annotations with SpotBugs annotations, and removal of ErrorProne compile-time annotations. No algorithmic logic was modified.

## Apache License, Version 2.0

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
