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

## Acesso pela rede

A API escuta em todas as interfaces IPv4 (`0.0.0.0`), na porta 8080 por padrão. Para restringi-la novamente ao próprio computador, defina `$env:SERVER_ADDRESS = "127.0.0.1"` antes de iniciá-la. Identifique o IPv4 do servidor com `ipconfig` e, nos outros computadores, use `http://IP_DO_SERVIDOR:8080` como endereço da API. Não use `localhost` no frontend remoto para acessar o servidor.

Para acesso pelo navegador, configure também as origens confiáveis do frontend, separadas por vírgula e incluindo protocolo e porta. Por exemplo:

```powershell
$env:CORS_ALLOWED_ORIGINS = "http://localhost:4200,http://192.168.1.10:4200"
.\mvnw.cmd spring-boot:run
```

O padrão permite apenas `http://localhost:4200`; `localhost` corresponde ao computador que abre o navegador. Ao substituir a lista, inclua todas as origens que devem continuar autorizadas. Reinicie a API após alterar as variáveis.

Se o firewall bloquear conexões, um administrador pode criar uma regra de entrada TCP para a porta 8080, limitada ao perfil privado e à sub-rede local:

```powershell
New-NetFirewallRule -DisplayName "Estoke API" -Direction Inbound -Action Allow -Protocol TCP -LocalPort 8080 -Profile Private -RemoteAddress LocalSubnet
```

Libere a porta somente em redes confiáveis. A autenticação JWT continua necessária nos endpoints protegidos; o login e o cadastro do primeiro usuário são públicos. HTTP não criptografa credenciais ou tokens. Use HTTPS para acesso fora de um ambiente confiável e não exponha a porta diretamente à internet.

## Autenticação

- Os endpoints de `/usuarios` exigem JWT de um administrador ativo. A única exceção é o cadastro público do primeiro usuário.
- `POST /usuarios`: cria usuário; recebe `nome`, `login`, `senha`, `papel` (`ADMIN` ou `VENDEDOR`, padrão `VENDEDOR`) e `ativo`. O primeiro usuário sempre recebe o papel `ADMIN`.
- `GET /usuarios`, `GET /usuarios/{id}`: consultam usuários (a senha nunca é retornada).
- `PUT /usuarios/{id}`: altera nome, login, papel e situação; a senha só é trocada se informada. Não é possível inativar ou rebaixar o próprio usuário, nem deixar o sistema sem um administrador ativo.
- `DELETE /usuarios/{id}`: exclusão lógica (inativa o usuário, que deixa de conseguir autenticar). Usuários criados antes do cadastro de papéis são tratados como `ADMIN` ativos.
- `POST /auth/login`: recebe `login` e `senha`, retorna `accessToken`, `tokenType` e `expiresIn`.
- `GET /auth/session`: verifica o token enviado em `Authorization: Bearer <token>` e retorna sua validade, login, nome, papel atual e expiração. Para usuários antigos sem nome cadastrado, retorna o login como nome.
- `POST /auth/logout`: revoga o token enviado no cabeçalho `Authorization`.

## Fabricantes

Endpoints protegidos por JWT:

- `POST /fabricantes`: cadastra fabricante ativo; nome obrigatório e único.
- `GET /fabricantes`: lista fabricantes.
- `PUT /fabricantes/{id}`: altera nome, CNPJ, estado, cidade e telefone. O nome continua obrigatório e único; IDs inexistentes retornam 404.
- `DELETE /fabricantes/{id}`: inativa o fabricante sem remover o registro.

## Clientes

Todos os endpoints de clientes exigem um JWT válido no cabeçalho `Authorization: Bearer <token>`.

- `POST /clientes`: cadastra um cliente.
- `GET /clientes`: lista os clientes, incluindo inativos.
- `GET /clientes/{id}`: consulta um cliente pelo ID.
- `PUT /clientes/{id}`: altera nome, CPF, data de nascimento, endereços e telefone.
- `DELETE /clientes/{id}`: realiza exclusão lógica, marcando o cliente como inativo.

O cadastro e a alteração recebem `nome`, `cpf` (11 dígitos numéricos), `dataNascimento`, `enderecoResidencial`, `enderecoTrabalho`, `telefone` e `email` (opcional). A data de cadastro é definida automaticamente. Para executar os testes, use `.\mvnw.cmd test`.

## Produtos

Todos os endpoints de produtos exigem um JWT válido:

- `POST /produtos`: cadastra um produto.
- `GET /produtos`: lista os produtos, incluindo inativos.
- `GET /produtos/{id}`: consulta um produto pelo ID.
- `PUT /produtos/{id}`: altera os dados do produto.
- `DELETE /produtos/{id}`: inativa o produto sem removê-lo.

O cadastro e a alteração recebem `nome`, `cor`, `tamanho`, `genero`, `tipoTecido`, `fabricanteId`, `peso`, `gramatura`, `detalhes`, `valorCompra`, `valorVenda`, `valorPromocional` e `quantidadeEstoque`. `codigoBarras` (EAN-13 interno) e `qrCode` são gerados no cadastro e preservados em alterações. O QR code textual combina os dados do produto, a data e o ID. O fabricante é opcional; se informado, precisa existir. `genero` e `tipoTecido` usam os valores publicados nos endpoints `/generos` e `/tipos-tecido`.

## Configurações

Todos os endpoints exigem um JWT válido:

- `POST /configuracoes`: cadastra uma configuração.
- `GET /configuracoes`: lista as configurações, incluindo inativas.
- `GET /configuracoes/{id}`: consulta uma configuração.
- `PUT /configuracoes/{id}`: altera a configuração.
- `DELETE /configuracoes/{id}`: inativa a configuração sem removê-la.

O cadastro e a alteração recebem `chave`, `valor`, `descricao` e `ativo`. A chave é obrigatória, única (diferenciando maiúsculas de minúsculas), tem até 255 caracteres e é armazenada sem espaços nas extremidades. O valor é obrigatório, mas pode ser uma string vazia; a descrição é opcional. Se `ativo` for omitido, uma nova configuração será ativa e uma configuração existente manterá seu estado. `criadoEm` e `atualizadoEm` são definidos pelo servidor. IDs inexistentes retornam 404.

## Vendas

Os endpoints exigem JWT:

- `GET /vendas`: filtros opcionais `numero`, `cliente`, `inicio`, `fim` (datas ISO) e `status`; paginação `pagina` (base zero) e `tamanho` (1 a 100). Retorna `content`, `number`, `totalPages` e `totalElements`.
- `GET /vendas/{id}`: dados, itens, pagamentos e histórico da venda.
- `POST /vendas`: cria rascunho e retorna o número gerado.
- `PUT /vendas/{id}`: atualiza somente rascunhos.
- `PATCH /vendas/{id}/finalizar`: finaliza o rascunho e baixa o estoque em uma transação.
- `PATCH /vendas/{id}/cancelar`: cancela rascunho ou venda finalizada; no segundo caso, repõe o estoque.
- `POST /vendas/{id}/pagamentos`: adiciona pagamento a uma venda finalizada.
- `PATCH /vendas/{id}/pagamentos/{pagamentoId}/confirmar`: confirma pagamento pendente de venda finalizada.

Para criar ou atualizar, envie `clienteId`, `dataVenda` (ISO, opcional na criação), `desconto` geral, `observacao`, `itens` com `produtoId`, `quantidade` inteira positiva e `desconto`, e `pagamentos` com `formaPagamento`, `valor`, `dataPagamento` opcional e `status`. Formas: `DINHEIRO`, `PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`, `TRANSFERENCIA`, `BOLETO`, `OUTROS`; status: `PAGO` ou `PENDENTE`.

O servidor valida cliente e produtos ativos, calcula os totais em centavos e captura o preço cadastrado ao adicionar o produto ao rascunho. Preços e nomes dos itens são preservados na venda. Pagamentos podem ser parciais; a soma dos valores pagos e pendentes não pode exceder o total. Não há troco automático. Cancelamentos preservam os pagamentos registrados e **não fazem estorno**; qualquer devolução deve ser tratada fora do sistema. O cadastro de clientes existente permite pesquisa por nome e CPF, não CNPJ.
