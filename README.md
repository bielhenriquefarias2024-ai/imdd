# IMDD para Paper 1.21.11

Port do mod IMDD (NeoForge 1.21.4, feito no MCreator) para plugin Paper.

## Como compilar
**Opção A – Maven local (Java 21):** `mvn package` → o jar sai em `target/IMDD-Paper-1.0.0.jar`.

**Opção B – sem instalar nada:** suba esta pasta num repositório do GitHub; a aba *Actions* roda o build
(`.github/workflows/build.yml`) e você baixa o jar em *Artifacts*.

## Instalar
Coloque o jar em `plugins/` do servidor (Paper 1.21.11, Java 21) e reinicie. Não precisa de resource pack.

## Comandos (permissão `imdd.admin`, padrão: OP)
- `/relics` – abre o menu; clique numa relíquia para pegar
- `/relics give <relíquia> [jogador]`
- `/fanbase` – entrega Relíquia da Tartaruga + Relíquia da Fome
