# Estoke API

## Executar

Configure `JWT_SECRET` com uma chave aleatória de pelo menos 32 bytes codificada em Base64 antes de iniciar a aplicação. No PowerShell:

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
.\mvnw.cmd spring-boot:run
```

Mantenha a chave fora do código e use o mesmo valor entre reinicializações para validar tokens emitidos anteriormente. Os tokens expiram em uma hora.

O SQLite usa WAL e aguarda até 10 segundos por um bloqueio de escrita. Como ele permite apenas um escritor por vez, evite executar múltiplas instâncias da API ou manter ferramentas externas fazendo transações abertas no mesmo arquivo `estoque.db`.

## Autenticação

- `POST /usuarios`: cria usuário; recebe `login` e `senha`.
- `POST /auth/login`: recebe `login` e `senha`, retorna `accessToken`, `tokenType` e `expiresIn`.
- `GET /auth/session`: verifica o token enviado em `Authorization: Bearer <token>` e retorna sua validade, login e expiração.
- `POST /auth/logout`: revoga o token enviado no cabeçalho `Authorization`.

## Fabricantes

Endpoints protegidos por JWT:

- `POST /fabricantes`: cadastra fabricante; nome obrigatório e único.
- `GET /fabricantes`: lista fabricantes.
- `PUT /fabricantes/{id}`: altera nome, CNPJ, estado, cidade e telefone. O nome continua obrigatório e único; IDs inexistentes retornam 404.

## Clientes

Todos os endpoints de clientes exigem um JWT válido no cabeçalho `Authorization: Bearer <token>`.

- `POST /clientes`: cadastra um cliente.
- `GET /clientes`: lista os clientes, incluindo inativos.
- `GET /clientes/{id}`: consulta um cliente pelo ID.
- `PUT /clientes/{id}`: altera nome, CPF, data de nascimento, endereços e telefone.
- `DELETE /clientes/{id}`: realiza exclusão lógica, marcando o cliente como inativo.

O cadastro e a alteração recebem `nome`, `cpf` (11 dígitos numéricos), `dataNascimento`, `enderecoResidencial`, `enderecoTrabalho` e `telefone`. A data de cadastro é definida automaticamente. Para executar os testes, use `.\mvnw.cmd test`.

## Produtos

Todos os endpoints de produtos exigem um JWT válido:

- `POST /produtos`: cadastra um produto.
- `GET /produtos`: lista os produtos, incluindo inativos.
- `GET /produtos/{id}`: consulta um produto pelo ID.
- `PUT /produtos/{id}`: altera os dados do produto.
- `DELETE /produtos/{id}`: inativa o produto sem removê-lo.

O cadastro e a alteração recebem `nome`, `cor`, `tamanho`, `genero`, `tipoTecido`, `fabricanteId`, `peso`, `gramatura`, `detalhes`, `valorCompra`, `valorVenda`, `valorPromocional` e `quantidadeEstoque`. `codigoBarras` (EAN-13 interno) e `qrCode` são gerados no cadastro e preservados em alterações. O QR code textual combina os dados do produto, a data e o ID. O fabricante é opcional; se informado, precisa existir. `genero` e `tipoTecido` usam os valores publicados nos endpoints `/generos` e `/tipos-tecido`.
