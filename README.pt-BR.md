# Reelio 🎬

**Rastreador de filmes livre e de código aberto para Android, com estatísticas detalhadas.**
Registre o que assiste, mantenha a lista Para assistir e suas listas, dê notas e veja para onde vai o seu tempo.

[English](README.md) · [Privacidade](PRIVACY.md) · [Como contribuir](CONTRIBUTING.md) · [Ko-fi](https://ko-fi.com/pernambucopirate)

O Reelio está em **português (Brasil), inglês, espanhol, chinês simplificado, hindi, francês, árabe, bengali, russo e urdu**.
Funciona do **Android 5.0 em diante** e se adapta a celulares, tablets, dobráveis e à tela na horizontal.

## Recursos

- **Descobrir**: carrossel em alta, recomendados para você (com base nos favoritos e notas), em cartaz, em breve, populares, mais bem avaliados e gêneros; explorar com filtros (gêneros, ano, nota mínima, votos, idioma original, ordenação), ocultar os já vistos, rolagem infinita.
- **Busca** de filmes e pessoas (`matrix 1999` filtra pelo ano).
- **Página do filme**: fundo, pôster, classificação indicativa, nota do TMDB e também **IMDb, Rotten Tomatoes e Metacritic** (via OMDb) e prêmios, sinopse, trailers, onde assistir (streaming, aluguel, compra), elenco, equipe, informações (orçamento, bilheteria, retorno, países, idiomas, produtoras), coleção, palavras-chave, recomendações e semelhantes, links para TMDB/IMDb/Letterboxd/JustWatch, compartilhar. Filmes salvos funcionam offline.
- **Sua relação com cada filme**: várias exibições (reassistidos) com data, várias de uma vez ou "sem data", nota de 1 a 10, favorito, Para assistir, anotações e listas personalizadas.
- **Biblioteca**: Assistidos, Para assistir, Favoritos, Em breve (com contagem regressiva) e Listas; grade ou lista, 11 ordenações, filtro por gênero, busca e "Sortear" por duração.
- **Diário** com todas as exibições por mês, filtro por ano e marcação de reassistidos.
- **Pessoas**: biografia, idade, filmografia de atuação e equipe, filtros vistos/não vistos, quantos filmes dela você viu e sua nota média.
- **Coleções**: progresso da franquia e botão para adicionar os que faltam.
- **Estatísticas** (tudo, últimos 12 meses ou por ano): filmes, horas, reassistidos, média por mês, mapa de calor, sequências, dia/mês mais ativo, gráficos por ano/mês/dia da semana (filmes ou horas), gêneros, suas notas × TMDB e IMDb, décadas, atores/diretores/roteiristas/produtores mais vistos, países, idiomas, estúdios, franquias, recordes, "você × o público", curiosidades e números da lista Para assistir.
- **Avisos de estreia** dos filmes da lista Para assistir.
- **Backup**: exportar/importar JSON (mescla, nunca duplica), backup automático diário no **seu próprio Nextcloud** e importação do **Showly** e do **Letterboxd**.
- Tema claro/escuro/sistema, Material You, preto absoluto (AMOLED), rolagem a 120 Hz, idioma do app, idioma do conteúdo e região.

## Primeiros passos

O Reelio precisa de uma **chave gratuita do TMDB** (é de lá que vêm os dados dos filmes):

1. Crie uma conta em <https://www.themoviedb.org>.
2. Vá em **Configurações › API** e peça uma chave de desenvolvedor (uso pessoal).
3. Cole a **Chave da API (v3)** ou o **Token de leitura (v4)** na primeira tela do Reelio.

**Opcional – IMDb e Metacritic como notas principais:** pegue uma chave grátis em <https://www.omdbapi.com/apikey.aspx>
(plano FREE, ative pelo link do e-mail) e cole em **Ajustes › Notas do IMDb, Rotten Tomatoes e Metacritic**.

## Baixar

Baixe o APK na página de [Releases](https://github.com/pernambucopirate/Reelio/releases).

## Compilar

Requisitos: JDK 17 e Android SDK (o Android Studio instala os dois).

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

Sem uma chave própria, o release sai assinado com a chave de debug (serve para instalar no seu celular).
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

## Android antigos

| Android | Diferença |
|---|---|
| 5.0 – 5.1 | Sem a opção de 120 Hz (o sistema não tem API de modos de tela). |
| 5.0 – 7.1 | Ícone quadrado (sem ícones adaptativos). Servidores Nextcloud com certificado Let's Encrypt podem exigir Android 7.1.1+. |
| 5.0 – 11 | Sem cores do Material You (exige Android 12). |
| 5.0 – 12 | O idioma é escolhido dentro do app (no 13+ também aparece em *Configurações › Idiomas do app*). |

## Créditos

Este produto usa a API do TMDB, mas não é endossado nem certificado pelo TMDB.
Os dados de onde assistir são fornecidos pelo JustWatch. As notas do IMDb, Rotten Tomatoes e Metacritic vêm do OMDb.

## Licença

O Reelio é software livre: você pode redistribuí-lo e/ou modificá-lo sob os termos da
**GNU General Public License v3.0 ou posterior**. Veja [LICENSE](LICENSE).

## Apoie o projeto

Eu criei este projeto para mim e, após usá-lo, decidi compartilhá-lo com os outros. Obrigado por usá-lo.

- ☕ [ko-fi.com/pernambucopirate](https://ko-fi.com/pernambucopirate)
- 🇧🇷 Pix: `7794a7c2-b1c8-4f7a-af95-3ae05116a46c`
