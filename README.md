# LandsX 2.0 — plugin land theo chunk (Paper 26.3 / Java 25)

Yêu cầu: Paper 26.3, JDK 25. Tùy chọn: Vault + plugin kinh tế, PlaceholderAPI.

## Build
    mvn clean package
Jar: `target/LandsX-2.0.0-paper26.3.jar` -> bỏ vào `plugins/`.
(Nếu Maven không tìm thấy paper-api 26.3.build.258-stable, sửa version trong pom.xml thành `[26.3.build,)`.)

## Lệnh
/land (GUI), create, claim, unclaim, delete confirm, trust, untrust, tp, setspawn,
warp, setwarp, delwarp, map, settings, manage, info, rename, reload

## Quyền
- landsx.admin  : quản lý mọi land, reload (op)
- landsx.bypass : bỏ qua bảo vệ, tiền, giới hạn (op)

## Placeholder
%lands_count% %lands_chunks_total% %lands_trusted_count% %lands_next_chunk_price%
%lands_in_land% %lands_current_name% %lands_current_owner% %lands_current_chunks%
%lands_current_members% %lands_current_role%

## Thay đổi so với bản 1.x
- Dùng Adventure (Component) thay cho ChatColor / BungeeCord chat.
- Chat input dùng AsyncChatEvent; metadata dùng getPluginMeta().
- api-version '26.3', biên dịch với release 25.
