package br.com.wakax.wakax_ecommerce.fornecedor.application.api.response;

import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

import br.com.wakax.wakax_ecommerce.fornecedor.domain.Fornecedor;
import br.com.wakax.wakax_ecommerce.pessoa.domain.StatusPessoa;
import lombok.Getter;

@Getter
public class FornecedorResponse {
  private final UUID id;
  private final String documento;
  private final String razaoSocial;
  private final String nomeFantasia;
  private final StatusPessoa status;

  @JsonInclude(JsonInclude.Include.NON_NULL)
  private final LocalDateTime dataReativacao;

  public FornecedorResponse(Fornecedor fornecedor) {
    this.id = fornecedor.getId();
    this.documento = fornecedor.getDocumento();
    this.razaoSocial = fornecedor.getRazaoSocial();
    this.nomeFantasia = fornecedor.getNomeFantasia();
    this.status = fornecedor.getPessoa().getStatus();
    this.dataReativacao = fornecedor.getDataReativacao();
  }
}
