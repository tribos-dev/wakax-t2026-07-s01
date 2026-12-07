package br.com.wakax.wakax_ecommerce.handler;

public enum ErrorCode {
  PEDIDO_NAO_ENCONTRADO("pedido.nao.encontrado"),
  PEDIDO_TRANSICAO_INVALIDA("pedido.transicao.invalida"),
  PEDIDO_NAO_PERMITE_ALTERACAO_ENDERECO("pedido.nao.permite.alteracao.endereco"),
  RASTREAMENTO_NAO_ENCONTRADO("rastreamento.nao.encontrado"),
  RASTREAMENTO_JA_EXISTE("rastreamento.ja.existe"),
  ACESSO_NEGADO("acesso.negado"),
  PRODUTO_NAO_ENCONTRADO("produto.nao.encontrado"),
  PRODUTO_DUPLICADO("produto.duplicado"),
  PRODUTO_JA_ATIVO("produto.ja.ativo"),
  PRODUTO_JA_INATIVO("produto.ja.inativo"),
  FORNECEDOR_NAO_ENCONTRADO("fornecedor.nao.encontrado"),
  FORNECEDOR_DUPLICADO("fornecedor.duplicado"),
  FORNECEDOR_COM_RESTRICAO("fornecedor.com.restricao"),
  CLIENTE_NAO_ENCONTRADO("cliente.nao.encontrado"),
  CARRINHO_NAO_ENCONTRADO("carrinho.nao.encontrado"),
  CARRINHO_ATIVO_NAO_EXISTE("carrinho.ativo.nao_existe"),
  CARRINHO_NAO_ATIVO("carrinho.nao.ativo"),
  ITEM_CARRINHO_NAO_ENCONTRADO("item-carrinho.nao.encontrado"),
  ITEM_CARRINHO_QUANTIDADE_MENOR_QUE_UM("item-carrinho.quantidade.menor.que.um"),
  PAGAMENTO_NAO_ENCONTRADO("pagamento.nao.encontrado"),
  PAGAMENTO_DO_PEDIDO_NAO_ENCONTRADO("pagamento.pedido.nao.encontrado"),
  PEDIDO_JA_POSSUI_PAGAMENTO("pedido.ja.possui.pagamento"),
  FORMA_PAGAMENTO_NAO_SUPORTADA("forma.pagamento.nao.suportada"),
  ESTOQUE_NAO_ENCONTRADO("estoque.nao.encontrado"),
  ESTOQUE_JA_EXISTE("estoque.ja.existe"),
  ESTOQUE_FILTROS_MUTUAMENTE_EXCLUSIVOS("estoque.filtros.mutuamente.exclusivos"),
  QUANTIDADE_INSUFICIENTE_ESTOQUE("quantidade.insuficiente.estoque"),
  QUANTIDADE_INVALIDA("quantidade.invalida"),
  CUSTO_INVALIDO("custo.invalido"),
  ESTOQUE_INVALIDO("estoque.invalido"),
  PAGAMENTO_JA_CONFIRMADO("pagamento.ja.confirmado"),
  PRECO_NAO_ENCONTRADO("preco.nao.encontrado"),
  PAGAMENTO_JA_PROCESSADO_COM_SUCESSO("pagamento.ja.processado.com.sucesso"),
  PAGAMENTO_NAO_PODE_SER_REPROCESSADO("pagamento.nao.pode.ser.reprocessado"),
  LIMITE_TENTATIVAS_PAGAMENTO_EXCEDIDO("pagamento.limite.tentativas.excedido"),
  PAGAMENTO_JA_PROCESSADO("pagamento.ja.processado"),
  VALIDACAO_INSCRICAO_ESTADUAL_TAMANHO("validacao.inscricaoestadual.tamanho"),
  VALIDACAO_RAZAO_SOCIAL_TAMANHO("validacao.razaosocial.tamanho"),
  VALIDACAO_NOME_FANTASIA_TAMANHO("validacao.nomefantasia.tamanho"),
  VALIDACAO_NOME_TAMANHO("validacao.fornecedor.nome.tamanho"),
  VALIDACAO_FORNECEDOR_EMAIL_TAMANHO("validacao.fornecedor.email.tamanho"),
  VALIDACAO_FORNECEDOR_EMAIL_INVALIDO("validacao.fornecedor.email.invalido"),
  VALIDACAO_FORNECEDOR_TELEFONE_TAMANHO("validacao.fornecedor.telefone.tamanho"),
  FORNECEDOR_JA_ATIVO("fornecedor.ja.ativo"),
  PEDIDO_STATUS_NAO_PERMITIDO_MANUALMENTE("pedido.status.nao.permitido.manualmente"),
  PAGAMENTO_NAO_ELEGIVEL_ESTORNO("pagamento.nao.elegivel.estorno"),
  PRODUTO_INATIVO("produto.inativo"),
  CRITERIO_NAO_INFORMADO("criterio.nao.informado"),
  PERIODO_INVALIDO("periodo.invalido"),
  LIMITE_INVALIDO("limite.invalido");

  private final String code;

  ErrorCode(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }
}
