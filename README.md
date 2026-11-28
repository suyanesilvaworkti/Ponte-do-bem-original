# Ponte do Bem

Sistema acadêmico para organização de doações e aproximação entre doadores e
beneficiários em situação de vulnerabilidade.

- **API:** Java 21, Spring Boot, Spring Data JPA, Spring Security e MySQL 8.4.
- **Frontend:** React, TypeScript, Vite e Tailwind CSS.
- **Execução recomendada:** Docker Compose, que inicia o frontend, a API e o banco.

## Início rápido com Docker

Este é o caminho recomendado para quem está baixando o projeto pela primeira
vez. Com Docker Compose, não é necessário instalar Java, Node.js ou MySQL na
máquina.

### 1. Instale e inicie o Docker

Instale o [Docker Desktop](https://docs.docker.com/get-docker/) ou o Docker
Engine com o plugin Docker Compose v2 e confirme que o serviço do Docker está
em execução. O Git também é necessário para clonar o repositório.

As portas `5173`, `8080` e `3306` precisam estar livres.

### 2. Baixe o projeto

Por Git:

```bash
git clone https://github.com/suyanesilvaworkti/Ponte-do-bem-original.git
cd Ponte-do-bem-original
```

Se baixou um arquivo ZIP, extraia-o e abra um terminal na pasta que contém
`docker-compose.yaml`.

### 3. Crie e configure o arquivo `.env`

Na raiz do projeto, copie o arquivo de exemplo:

Linux/macOS/Git Bash:

```bash
cp .env_example .env
```

Windows PowerShell:

```powershell
Copy-Item .env_example .env
```

Edite o `.env` e substitua os valores de exemplo das senhas. Gere também uma
chave JWT própria:

```bash
openssl rand -base64 32
```

Cole o resultado em `JWT_SECRET`. Não compartilhe essa chave nem publique o
arquivo `.env`; ele contém credenciais e não deve ser enviado ao Git.

No PowerShell, se o OpenSSL não estiver instalado, gere a chave com:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Configure, no mínimo, estes valores:

```dotenv
MYSQL_ROOT_PASSWORD=uma-senha-forte-para-o-mysql
MYSQL_DATABASE=ponte_do_bem
MYSQL_USER=ponte_user
MYSQL_PASSWORD=uma-outra-senha-forte
JWT_SECRET=COLE_A_CHAVE_GERADA_AQUI
ADMIN_NOME=Administrador
ADMIN_EMAIL=admin@pontedobem.local
ADMIN_PASSWORD=uma-senha-com-pelo-menos-8-caracteres
```

Use senhas diferentes para o MySQL e para o administrador. O arquivo
`.env_example` contém valores de demonstração: troque-os antes de iniciar.

### 4. Inicie os serviços

Execute o comando na raiz do projeto:

```bash
docker compose up --build -d
```

Na primeira execução, o Docker baixa as imagens, instala as dependências,
compila o frontend e inicia os serviços. Confira se estão em execução:

```bash
docker compose ps
```

Se algum serviço não iniciar, consulte os logs:

```bash
docker compose logs -f
```

Para acompanhar apenas a API:

```bash
docker compose logs -f backend
```

O comando de logs pode ser encerrado com `Ctrl+C` sem parar os containers.

### 5. Acesse o sistema

- **Aplicação:** http://localhost:5173
- **API:** http://localhost:8080
- **Verificação da API:** http://localhost:8080/api/health
- **Documentação da API (Swagger):** http://localhost:8080/swagger-ui/index.html

Na tela inicial, entre com o e-mail e a senha definidos em `ADMIN_EMAIL` e
`ADMIN_PASSWORD`. Na primeira inicialização, a API cria esse administrador se
o e-mail estiver preenchido, a senha tiver pelo menos oito caracteres e ainda
não existir uma conta ADMIN nem uma conta com esse e-mail. Alterar esses valores
depois não troca a senha de uma conta já criada.

O Hibernate cria e atualiza as tabelas automaticamente. Para a inicialização
normal, não é necessário importar manualmente `banco_do_projeto.sql`.

## Parar, reiniciar e apagar os dados

Parar os containers preservando o banco:

```bash
docker compose down
```

Iniciar novamente:

```bash
docker compose up -d
```

Os dados do MySQL ficam no volume `mysql_data` e são mantidos por
`docker compose down`. Para apagar o banco e começar do zero:

```bash
docker compose down -v
```

> **Atenção:** `docker compose down -v` apaga permanentemente os dados do banco
> armazenados nos volumes do projeto. Use-o somente se realmente quiser
> reinicializar o banco. Se alterar as variáveis do MySQL após a criação do
> volume, elas não reconfiguram automaticamente o banco já existente.

## Executar frontend e API localmente

Use esta opção para desenvolver sem executar todos os serviços em containers.
São necessários:

- Docker com Compose v2, para executar o MySQL;
- JDK 21, para executar a API;
- Node.js 22 ou superior e npm, para executar o frontend.

### 1. Configure o `.env`

Siga os passos de criação e configuração do `.env` da seção anterior.

### 2. Inicie o banco de dados

Na raiz do projeto:

```bash
docker compose up -d database
```

O banco fica disponível em `localhost:3306`. Aguarde o container ficar
saudável antes de iniciar a API:

```bash
docker compose ps
```

### 3. Inicie a API

Em Linux/macOS/Git Bash, na raiz do projeto:

```bash
set -a
source .env
set +a
cd backend
./mvnw spring-boot:run
```

No Windows PowerShell, na raiz do projeto:

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^([^#=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1], $matches[2], 'Process')
  }
}
Set-Location backend
.\mvnw.cmd spring-boot:run
```

Mantenha esse terminal aberto. A API estará disponível em
http://localhost:8080.

### 4. Inicie o frontend

Abra outro terminal:

```bash
cd frontend
npm ci
npm run dev
```

Acesse http://localhost:5173. O servidor Vite encaminha as chamadas `/api` para
a API em `localhost:8080`.

## Testes e build

Os testes da API usam um banco H2 em memória; não é necessário iniciar o MySQL
para executá-los.

Linux/macOS:

```bash
cd backend
./mvnw test
```

Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd test
```

Para compilar o frontend:

```bash
cd frontend
npm ci
npm run build
```

## Funcionalidades

- Login e criação de contas com autenticação JWT.
- Cadastro e gerenciamento de beneficiários, doadores e tipos de beneficiário,
  conforme as permissões de cada perfil.
- Cadastro de itens, consulta de solicitações e acompanhamento de entregas.
- Doadores podem consultar os pedidos relacionados aos próprios itens; a tela
  mostra os detalhes da solicitação, não uma conversa por mensagens.
- Relatórios resumidos para o perfil ADMIN.

## Estrutura do projeto

```text
.
├── backend/              # API Spring Boot e testes
├── frontend/             # Aplicação React
├── banco_do_projeto.sql  # Script SQL do projeto
├── docker-compose.yaml   # Frontend, API e MySQL
└── .env_example          # Modelo das variáveis de ambiente
```

## Equipe

- Suyane Silva de Oliveira
- Camila Lima Jesus
- Lucas Vinicius Ribeiro
- Pedro Henrique Ferreira

## Licença

Projeto acadêmico para estudo e desenvolvimento da comunidade.
