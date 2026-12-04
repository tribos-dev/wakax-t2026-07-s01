package br.com.wakax.wakax_ecommerce.carrinho.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.RestController;

import br.com.wakax.wakax_ecommerce.carrinho.api.request.AlterarQuantidadeItemCarrinhoRequest;
import br.com.wakax.wakax_ecommerce.carrinho.api.request.CarrinhoPaginacaoRequest;
import br.com.wakax.wakax_ecommerce.carrinho.api.request.ItemCarrinhoRequest;
import br.com.wakax.wakax_ecommerce.carrinho.api.response.CarrinhoListPageResponse;
import br.com.wakax.wakax_ecommerce.carrinho.api.response.CarrinhoResponse;
import br.com.wakax.wakax_ecommerce.carrinho.application.service.CarrinhoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@Log4j2
@RestController
@RequiredArgsConstructor
public class CarrinhoController implements CarrinhoAPI {

  private final CarrinhoService carrinhoService;

  @Override
  public CarrinhoResponse adicionaItemNoCarrinho(UUID idCliente, ItemCarrinhoRequest itemCarrinho) {
    log.info("[start] CarrinhoController - adicionaItemNoCarrinho");
    CarrinhoResponse carrinho = carrinhoService.adicionaItemNoCarrinho(idCliente, itemCarrinho);
    log.debug("[finish] CarrinhoController - adicionaItemNoCarrinho");
    return carrinho;
  }

  @Override
  public CarrinhoResponse buscaCarrinhoPorId(UUID idCliente, UUID idCarrinho) {
    log.info("[start] CarrinhoController - buscaCarrinhoPorId");
    CarrinhoResponse carrinho = carrinhoService.buscaCarrinhoPorId(idCliente, idCarrinho);
    log.debug("[finish] CarrinhoController - buscaCarrinhoPorId");
    return carrinho;
  }

  @Override
  public CarrinhoListPageResponse listaCarrinhosDoCliente(
      UUID idCliente, CarrinhoPaginacaoRequest carrinhoPaginacaoRequest) {
    log.debug("[start] CarrinhoController - listaCarrinhosDoCliente");
    CarrinhoListPageResponse carrinhos =
        carrinhoService.listaCarrinhosDoCliente(idCliente, carrinhoPaginacaoRequest);
    log.debug("[finish] CarrinhoController - listaCarrinhosDoCliente");
    return carrinhos;
  }

  @Override
  public void alterarQuantidadeItem(
      UUID idCliente, UUID idCarrinho, UUID idItem, AlterarQuantidadeItemCarrinhoRequest request) {
    log.debug("[start] CarrinhoController - alterarQuantidadeItem");
    carrinhoService.alterarQuantidadeItemCarrinho(idCliente, idCarrinho, idItem, request);
    log.debug("[finish] CarrinhoController - alterarQuantidadeItem");
  }

  @Override
  public void removeItemDoCarrinho(UUID idCliente, UUID idCarrinho, UUID idItem) {
    log.info("[start] CarrinhoController - removeItemDoCarrinho");
    carrinhoService.removeItemDoCarrinho(idCliente, idCarrinho, idItem);
    log.debug("[finish] CarrinhoController - removeItemDoCarrinho");
  }
}
