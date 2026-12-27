# LwAntiBot

[![Paper](https://img.shields.io/badge/Paper-1.21-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-1.0.0-blue?style=flat-square)

Защита от ботов, флуда входа и пинг-спама

[Скачать последний релиз](https://github.com/InkVortexOff/LwAntiBot/releases/latest) · [Все релизы](https://github.com/InkVortexOff/LwAntiBot/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/LwAntiBot/issues)

## Возможности

- **Защита от ботов, флуда входа и пинг-спама**
- Команда `/lwab` — Управление LwAntiBot
- Гибкая конфигурация (`config.yml`): разделы `protocol`, `storage`, `motd-check`, `client-brand`, `console-filter`, `settings`, `messages`.
- Необязательные интеграции: ProtocolLib.

## Команды

| Команда | Описание |
| --- | --- |
| `/lwab` | Управление LwAntiBot · `/lwab help` |

## Права

| Право | Назначение |
| --- | --- |
| `lwab.admin` | Все команды LwAntiBot |
| `lwab.captcha.bypass` | Не проходить ежечасную капчу |
| `lwab.brand.bypass` | Не проверять client brand |
| `lwab.limits.bypass` | Не ограничивать частоту пакетов |

## Установка

1. Скачайте `LwAntiBot-1.0.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Запустите сервер — конфигурация появится в `plugins/LwAntiBot/config.yml`.

## Сборка из исходников

```bash
mvn clean package
```

ProtocolLib берётся из JitPack (`com.github.dmulloy2:ProtocolLib:5.3.0`).

## Автор

Разработано студией **InkVortexOff**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
