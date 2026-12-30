# SkyNetwork

VpnService 弱网模拟工具。

构建未签名包: `gradle assembleRelease`
产物: `app/build/outputs/apk/release/app-release-unsigned.apk`

签名: `apksigner sign --ks my.jks --out SkyNetwork.apk app-release-unsigned.apk`
