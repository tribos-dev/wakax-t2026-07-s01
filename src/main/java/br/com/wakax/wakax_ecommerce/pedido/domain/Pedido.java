package br.com.wakax.wakax_ecommerce.pedido.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.persistence.*;
import javax.validation.constraints.*;

import org.springframework.http.HttpStatus;

import br.com.wakax.wakax_ecommerce.carrinho.domain.Carrinho;
import br.com.wakax.wakax_ecommerce.carrinho.domain.ItemCarrinho;
import br.com.wakax.wakax_ecommerce.cliente.domain.Cliente;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.EnderecoUpdateRequest;
import br.com.wakax.wakax_ecommerce.pedido.application.api.request.PedidoRequest;
import br.com.wakax.wakax_ecommerce.pessoa.domain.Endereco;
import lombok.*;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Pedido {
  @Id @GeneratedValue private UUID id;

  @ManyToOne(optional = false)
  @JoinColumn(nullable = false)
  @NotNull
  private Cliente cliente;

  @Column(nullable = false)
  @NotNull
  private LocalDateTime dataPedido;

  @Column(name = "data_atualizacao", nullable = false)
  @NotNull
  private LocalDateTime dataAtualizacao;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  @NotNull
  private StatusPedido status;

  @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
  @NotNull
  private List<ItemPedido> itensPedido;

  @Column(nullable = false)
  @NotNull
  @PositiveOrZero
  private BigDecimal valorTotal;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  @NotNull
  private FormaPagamento formaPagamento;

  @ManyToOne(optional = false, cascade = CascadeType.PERSIST)
  @JoinColumn(nullable = false)
  @NotNull
  private Endereco enderecoEntrega;

  @OneToOne(mappedBy = "pedido")
  private Rastreamento rastreamento;

  @Column(name = "motivo_cancelamento")
  private String motivoCancelamento;

  public Pedido(PedidoRequest request, Carrinho carrinho) {
    this.cliente = carrinho.getCliente();
    this.dataPedido = LocalDateTime.now();
    this.dataAtualizacao = LocalDateTime.now();
    this.status = StatusPedido.CRIADO;
    this.formaPagamento = request.getFormaPagamento();
    this.enderecoEntrega = carrinho.getCliente().getPessoa().getEnderecos().get(0);
    this.itensPedido = mapearItensCarrinhoParaPedido(carrinho.getItensCarrinho());
    this.valorTotal = calcularValorTotal();
  }

  private List<ItemPedido> mapearItensCarrinhoParaPedido(List<ItemCarrinho> itensCarrinho) {
    return itensCarrinho.stream().map(this::mapearItem).collect(Collectors.toList());
  }

  private ItemPedido mapearItem(ItemCarrinho item) {
    var produto = item.getProduto();
    var valor = produto.getPrecos().get(0).getValor();
    return ItemPedido.builder()
        .produto(produto)
        .quantidade(item.getQuantidade())
        .valorUnitario(valor)
        .pedido(this)
        .build();
  }

  private BigDecimal calcularValorTotal() {
    return itensPedido.stream()
        .map(i -> i.getValorUnitario().multiply(BigDecimal.valueOf(i.getQuantidade())))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  public void marcarComoPago() {
    atualizarStatus(StatusPedido.PAGO);
  }

  public void aguardarPagamento() {
    atualizarStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
  }

  public void cancelar(String motivo) {
    atualizarStatus(StatusPedido.CANCELADO);
    this.motivoCancelamento = motivo;
  }

  public void atualizarStatus(StatusPedido novoStatus) {
    if (this.status == null || !this.status.podeTransicionarPara(novoStatus)) {
      throw new APIException(
          HttpStatus.CONFLICT, ErrorCode.PEDIDO_TRANSICAO_INVALIDA, this.status, novoStatus);
    }

    this.status = novoStatus;
    this.dataAtualizacao = LocalDateTime.now();
  }

  public void desfazPagamento() {
    this.status = StatusPedido.CRIADO;
  }

  @PreUpdate
  protected void onUpdate() {
    this.dataAtualizacao = LocalDateTime.now();
  }

  public boolean podeAlterarEndereco() {
    return status == StatusPedido.CRIADO
        || status == StatusPedido.PAGO
        || status == StatusPedido.AGUARDANDO_PAGAMENTO;
  }

  public void alteraEndereco(EnderecoUpdateRequest enderecoNovo) {
    // this.dataAtualizacao = LocalDateTime.now();
    this.enderecoEntrega =
        Endereco.builder()
            .pessoa(this.cliente.getPessoa())
            .logradouro(enderecoNovo.getLogradouro())
            .numero(enderecoNovo.getNumero())
            .complemento(enderecoNovo.getComplemento())
            .bairro(enderecoNovo.getBairro())
            .cidade(enderecoNovo.getCidade())
            .estado(enderecoNovo.getEstado())
            .cep(enderecoNovo.getCep())
            .build();
  }
}
