<div align="center">

<img src="docs/icon.svg" width="128" alt="Logo do Reelio"><br>

# Reelio

**Rastreador de filmes livre e de código aberto para Android, com estatísticas detalhadas.**

Registre o que assiste, mantenha a lista Para assistir e suas listas, dê notas e veja para onde vai o seu tempo.

[English](README.md) · [Privacidade](PRIVACY.md) · [Como contribuir](CONTRIBUTING.md) · [Ko-fi](https://ko-fi.com/pernambucopirate) · [Licença: GPL-3.0](LICENSE)

</div>

- 🎞️ **Seus filmes, seu aparelho.** Tudo o que você registra fica no seu celular, a menos que você ative o backup no seu próprio Nextcloud.
- 🌍 **10 idiomas:** português (Brasil), inglês, espanhol, chinês simplificado, hindi, francês, árabe, bengali, russo e urdu.
- 📱 **Android 5.0 em diante**, para celulares, tablets, dobráveis e telas na horizontal.
- 🌓 Temas claro, escuro, do sistema e Material You, com preto absoluto (AMOLED) no Android 12+.

## Capturas de tela

<div align="center">
<table>
<tr><td align="center" width="33%"><img src="docs/screenshots/01-discover.png" alt="Descobrir"><br><sub>Descobrir</sub></td><td align="center" width="33%"><img src="docs/screenshots/02-library.png" alt="Biblioteca"><br><sub>Biblioteca</sub></td><td align="center" width="33%"><img src="docs/screenshots/03-movie.png" alt="Página do filme"><br><sub>Página do filme</sub></td></tr>
<tr><td align="center" width="33%"><img src="docs/screenshots/04-where-to-watch.png" alt="Onde assistir e elenco"><br><sub>Onde assistir e elenco</sub></td><td align="center" width="33%"><img src="docs/screenshots/05-history.png" alt="Seu histórico e anotações"><br><sub>Seu histórico e anotações</sub></td><td align="center" width="33%"><img src="docs/screenshots/06-stats.png" alt="Visão geral das estatísticas"><br><sub>Visão geral das estatísticas</sub></td></tr>
<tr><td align="center" width="33%"><img src="docs/screenshots/07-genres.png" alt="Gêneros"><br><sub>Gêneros</sub></td><td align="center" width="33%"><img src="docs/screenshots/08-ratings.png" alt="Notas e décadas de lançamento"><br><sub>Notas e décadas de lançamento</sub></td><td align="center" width="33%"><img src="docs/screenshots/09-people.png" alt="Atores, diretores, roteiristas e produtores"><br><sub>Atores, diretores, roteiristas e produtores</sub></td></tr>
<tr><td align="center" width="33%"><img src="docs/screenshots/10-countries.png" alt="Países e idiomas"><br><sub>Países e idiomas</sub></td><td align="center" width="33%"><img src="docs/screenshots/11-franchises.png" alt="Franquias e coleções"><br><sub>Franquias e coleções</sub></td><td align="center" width="33%"><img src="docs/screenshots/12-fun-facts.png" alt="Recordes, curiosidades e watchlist"><br><sub>Recordes, curiosidades e watchlist</sub></td></tr>
</table>
</div>

## Recursos

| Área | O que faz |
|---|---|
| **Descobrir** | Carrossel em alta, recomendados para você (com base nos favoritos e notas), em cartaz, em breve, populares, mais bem avaliados e gêneros. Explore com filtros (gêneros, ano, nota mínima, votos, idioma original, ordenação), oculte os já vistos e role a lista sem fim. |
| **Busca** | Filmes e pessoas. `matrix 1999` filtra pelo ano. |
| **Página do filme** | Fundo, pôster, classificação indicativa, nota do TMDB e também **IMDb, Rotten Tomatoes e Metacritic** (via OMDb) e prêmios, sinopse, trailers, onde assistir (streaming, aluguel, compra), elenco, equipe, informações (orçamento, bilheteria, retorno, países, idiomas, produtoras), coleção, palavras-chave, recomendações e semelhantes, links para TMDB/IMDb/Letterboxd/JustWatch e compartilhamento. Filmes salvos funcionam offline. |
| **Sua relação com cada filme** | Várias exibições (reassistidos) com data, várias de uma vez ou "sem data", nota de 1 a 10, favorito, Para assistir, anotações e listas personalizadas. |
| **Biblioteca** | Assistidos, Para assistir, Favoritos, Em breve (com contagem regressiva) e Listas. Grade ou lista, 11 ordenações, filtro por gênero, busca e "Sortear" por duração. |
| **Diário** | Todas as exibições por mês, filtro por ano e marcação de reassistidos. |
| **Pessoas** | Biografia, idade, filmografia de atuação e equipe, filtros vistos/não vistos, quantos filmes dela você viu e sua nota média. |
| **Coleções** | Progresso da franquia e botão para adicionar os que faltam. |
| **Estatísticas** | Tudo, últimos 12 meses ou por ano: filmes, horas, reassistidos, média por mês, mapa de calor, sequências, dia e mês mais ativos, gráficos por ano, mês ou dia da semana (filmes ou horas), gêneros, suas notas × TMDB e IMDb, décadas, atores, diretores, roteiristas e produtores mais vistos, países, idiomas, estúdios, franquias, recordes, "você × o público", curiosidades e números da lista Para assistir. |
| **Avisos** | Avisos de estreia dos filmes da lista Para assistir. |
| **Backup** | Exportar e importar JSON (mescla, nunca duplica), backup automático diário no **seu próprio Nextcloud** e importação do **Showly** e do **Letterboxd**. |
| **Ajustes** | Idioma do app, idioma do conteúdo e região, rolagem a 120 Hz e opções de tema. |

## Primeiros passos

O Reelio precisa de uma **chave gratuita do TMDB**, que é de onde vêm os dados dos filmes:

1. Crie uma conta em <https://www.themoviedb.org>.
2. Vá em **Configurações › API** e peça uma chave de desenvolvedor (uso pessoal).
3. Cole a **Chave da API (v3)** ou o **Token de leitura (v4)** na primeira tela do Reelio.

**Opcional: IMDb e Metacritic como notas principais.** Pegue uma chave grátis em <https://www.omdbapi.com/apikey.aspx>
(plano FREE, ative pelo link do e-mail) e cole em **Ajustes › Notas do IMDb, Rotten Tomatoes e Metacritic**.

## Baixar

Baixe o APK na página de [Releases](https://github.com/pernambucopirate/Reelio/releases) e abra-o, ou instale a partir de um computador:

```bash
adb install -r Reelio.apk
```

## Android antigos

Tudo funciona a partir do Android 5.0, com algumas diferenças impostas pelo sistema:

| Android | Diferença |
|---|---|
| 5.0 – 5.1 | Sem a opção de 120 Hz (o sistema não tem API de modos de tela). |
| 5.0 – 7.1 | Ícone quadrado (sem ícones adaptativos). Servidores Nextcloud com certificado Let's Encrypt podem exigir Android 7.1.1+. |
| 5.0 – 11 | Sem cores do Material You (exige Android 12). |
| 5.0 – 12 | O idioma é escolhido dentro do app (no Android 13+ também aparece em *Configurações › Idiomas do app*). |

## Compilar

Requisitos: **JDK 17** e **Android SDK** (o Android Studio instala os dois).

```bash
git clone https://github.com/pernambucopirate/Reelio.git
cd Reelio
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

No Android Studio: **File › Open**, escolha a pasta, espere o Gradle sincronizar e use
**Build › Build App Bundle(s) / APK(s) › Build APK(s)** com a variante `release`
(**View › Tool Windows › Build Variants**). O build release é bem mais fluido que o debug.

Opcional: coloque `TMDB_API_KEY=sua_chave` no `local.properties` para já vir preenchida nos seus builds.

### Assinatura

Sem uma chave própria, o release sai assinado com a chave de debug, que serve para instalar no seu celular.
Para assinar com a sua, crie `app/keystore.properties` (fica fora do Git):

```properties
storeFile=/caminho/absoluto/para/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Crie a chave uma vez com:

```bash
keytool -genkeypair -v -keystore release.jks -alias reelio -keyalg RSA -keysize 4096 -validity 36500
```

Guarde-a bem: as atualizações precisam ser assinadas com a mesma chave.

O GitHub Actions compila o APK a cada envio e publica uma Release quando você envia uma tag `v*`.
Para assinar lá, crie os secrets `REELIO_KEYSTORE_BASE64` (`base64 -w0 release.jks`),
`REELIO_KEYSTORE_PASSWORD`, `REELIO_KEY_ALIAS` e `REELIO_KEY_PASSWORD`.

## Créditos

Este produto usa a API do TMDB, mas não é endossado nem certificado pelo TMDB.
Os dados de onde assistir são fornecidos pelo JustWatch. As notas do IMDb, Rotten Tomatoes e Metacritic vêm do OMDb.

## Licença

O Reelio é software livre: você pode redistribuí-lo e/ou modificá-lo sob os termos da
**GNU General Public License v3.0 ou posterior**. Veja [LICENSE](LICENSE).

## Apoie o projeto

Eu criei este projeto para mim e, após usá-lo, decidi compartilhá-lo com os outros. Obrigado por usá-lo.

- ☕ Ko-fi: [ko-fi.com/pernambucopirate](https://ko-fi.com/pernambucopirate)
- 🇧🇷 Pix: `7794a7c2-b1c8-4f7a-af95-3ae05116a46c`
