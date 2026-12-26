# Building any stage accepts the Android SDK licence:
# https://developer.android.com/studio/terms
FROM gradle:9.9.4-jdk17 AS base

ENV ANDROID_HOME=/opt/android-sdk
ENV PATH="${PATH}:${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools"

# Version and checksum come from https://dl.google.com/android/repository/repository2-3.xml
ARG CMDLINE_TOOLS=commandlinetools-linux-17093898_latest.zip
ARG CMDLINE_TOOLS_SHA1=004febf4fc1c08a429c3a8bb9811ce5b48c69652
RUN curl -fsSL -o /tmp/tools.zip "https://dl.google.com/android/repository/${CMDLINE_TOOLS}" \
    && echo "${CMDLINE_TOOLS_SHA1}  /tmp/tools.zip" | sha1sum -c - \
    && mkdir -p "${ANDROID_HOME}/cmdline-tools" \
    && unzip -q /tmp/tools.zip -d "${ANDROID_HOME}/cmdline-tools" \
    && mv "${ANDROID_HOME}/cmdline-tools/cmdline-tools" "${ANDROID_HOME}/cmdline-tools/latest" \
    && rm /tmp/tools.zip

# The installer leaves programs executable by root only, hence the chmod.
RUN yes | sdkmanager --licenses > /dev/null \
    && sdkmanager "platform-tools" "platforms;android-36" "build-tools;36.0.0" \
    && chmod -R a+rX "${ANDROID_HOME}"

# Created here so the named volume mounted over it belongs to the gradle user.
RUN install -d -o gradle -g gradle /home/gradle/.android /workspace

USER gradle
WORKDIR /workspace


# Separate from "base" so that changing the compile SDK does not download the emulator again.
FROM base AS sdk

USER root
RUN sdkmanager "platforms;android-37.2" && chmod -R a+rX "${ANDROID_HOME}/platforms"
USER gradle


FROM base AS emulator

USER root
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        libdbus-1-3 libfontconfig1 libgl1 libnss3 libpulse0 libx11-6 libx11-xcb1 \
        libxcb-cursor0 libxcomposite1 libxcursor1 libxdamage1 libxi6 libxkbfile1 libxtst6 \
    && rm -rf /var/lib/apt/lists/*

RUN sdkmanager "emulator" "system-images;android-36;google_apis;x86_64"

ENV ANDROID_AVD_HOME=/opt/avd
RUN mkdir -p "${ANDROID_AVD_HOME}" \
    && echo no | avdmanager create avd -n test -d pixel_6 -k "system-images;android-36;google_apis;x86_64"

# Shows the emulator's screen in a web browser. After the emulator itself, so changes here do not download it again.
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        novnc openbox tigervnc-standalone-server websockify \
        libxcb-icccm4 libxcb-image0 libxcb-keysyms1 libxcb-render-util0 libxcb-shape0 libxcb-xinerama0 libxkbcommon-x11-0 \
    && rm -rf /var/lib/apt/lists/* \
    && echo "hw.keyboard=yes" >> "${ANDROID_AVD_HOME}/test.avd/config.ini"

# Hides a warning about running inside a virtual machine, which would otherwise cover the screen at every start.
RUN mkdir -p "/root/.config/Android Open Source Project" \
    && printf '[General]\nshowNestedWarning=false\n' > "/root/.config/Android Open Source Project/Emulator.conf"

ENV PATH="${PATH}:${ANDROID_HOME}/emulator"
COPY emulator.sh /usr/local/bin/
# Runs as root because the group that owns /dev/kvm differs between hosts.
CMD ["sh", "/usr/local/bin/emulator.sh"]
