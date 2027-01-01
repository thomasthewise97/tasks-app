import { origin } from "@origin/ci";

origin({
  on: { pull_request: true, push: { branches: ["main"] } },
  jobs: {
    "unit-tests": {
      timeout: "30m",
      inputs: ["app/**", "gradle/**", "gradle.properties", "settings.gradle.kts", "build.gradle.kts", "gradlew"],
      steps: [
        "sudo apt-get update -qq && sudo apt-get install -y -qq unzip curl",
        "mkdir -p \"$HOME/android-sdk/cmdline-tools\" && curl -fsSL -o /tmp/cmdtools.zip https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip && unzip -q /tmp/cmdtools.zip -d /tmp/cmdtools && mkdir -p \"$HOME/android-sdk/cmdline-tools/latest\" && mv /tmp/cmdtools/cmdline-tools/* \"$HOME/android-sdk/cmdline-tools/latest/\"",
        "yes | \"$HOME/android-sdk/cmdline-tools/latest/bin/sdkmanager\" --licenses >/dev/null || true",
        "\"$HOME/android-sdk/cmdline-tools/latest/bin/sdkmanager\" \"platforms;android-36\" \"build-tools;35.0.0\" \"build-tools;36.0.0\"",
        "echo \"sdk.dir=$HOME/android-sdk\" > local.properties",
        "./gradlew testDebugUnitTest --no-daemon",
      ],
    },
  },
});
