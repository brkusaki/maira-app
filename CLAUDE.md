# App Maíra & Maya

App do Bruno para a Maíra e a Maya (PWA em `www/`, empacotado como APK Android com Capacitor).

## Regra principal: sempre publicar no final

Ao terminar qualquer alteração, publicar no mesmo turno, sem esperar o Bruno pedir:

1. Conferir antes: `node --check www/app.js` e, quando mexer em tela, olhar o resultado renderizado.
2. `git add` só dos arquivos da alteração.
3. Commit em português, curto e voltado ao usuário. A primeira linha vira o texto de "novidades" que aparece no app, então escreva como o Bruno e a Maíra vão ler (ex.: `Remédios: mostra a hora do alarme e permite corrigir a dose`).
4. `git fetch origin main` e `git rebase origin/main`, depois `git push origin HEAD:main`. Nunca usar `--force`.
5. Avisar em poucas linhas: o que foi publicado e que o app baixa a atualização sozinho em alguns minutos.

## Como a publicação funciona

- Todo push na `main` roda o workflow `.github/workflows/apk.yml`, que gera a versão nova e o app se atualiza sozinho.
- Só coloque `[apk]` na mensagem do commit quando mudar algo nativo (plugins, ícones, permissões, `android/`, `capacitor.config.json`). Mudança só em `www/` não precisa de APK novo.
- Não editar `www/versao.js` à mão: o workflow sobrescreve com o número da execução.

## Cuidados do projeto

- Os dados ficam no celular e sincronizam entre os dois celulares pelo Firebase (projeto "maira-maya"). Ao criar uma lista nova de registros, incluí-la em `SYNC_ARR` e na regra de duplicados do merge.
- Os horários dos alarmes vêm de `listaNotificacoes()`. Para mostrar "próximo alarme" na tela, use `proxAlarme(chave)` em vez de recalcular a conta.
- Testar visualmente em tela de celular (390 px), nos temas claro e escuro.
