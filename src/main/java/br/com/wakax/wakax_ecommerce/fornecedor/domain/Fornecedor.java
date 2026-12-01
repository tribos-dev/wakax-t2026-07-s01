package br.com.wakax.wakax_ecommerce.fornecedor.domain;

import java.time.LocalDateTime;
import java.util.UUID;

import javax.persistence.*;
import javax.validation.constraints.*;

import org.springframework.http.HttpStatus;

import br.com.wakax.wakax_ecommerce.fornecedor.application.api.request.FornecedorAlteracaoRequest;
import br.com.wakax.wakax_ecommerce.fornecedor.application.api.request.FornecedorRequest;
import br.com.wakax.wakax_ecommerce.handler.APIException;
import br.com.wakax.wakax_ecommerce.handler.ErrorCode;
import br.com.wakax.wakax_ecommerce.pessoa.domain.Pessoa;
import br.com.wakax.wakax_ecommerce.pessoa.domain.StatusPessoa;
import br.com.wakax.wakax_ecommerce.pessoa.domain.ValidationHelper;
import lombok.*;

@Entity
@Table(name = "fornecedor")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Fornecedor {
  @Id @GeneratedValue private UUID id;

  @OneToOne(cascade = CascadeType.ALL, optional = false)
  @JoinColumn(nullable = false, unique = true)
  @NotNull
  private Pessoa pessoa;

  @Column(length = 18, nullable = false, unique = true)
  @NotNull
  private String documento;

  @Column(nullable = false)
  @Size(max = 20)
  private String inscricaoEstadual;

  @Column(nullable = false)
  @Size(max = 100)
  private String razaoSocial;

  @Column(nullable = false)
  @Size(max = 100)
  private String nomeFantasia;

  @Column(nullable = false, name = "data_criacao")
  @NotNull
  private LocalDateTime dataCriacao;

  @Column(nullable = false, name = "data_edicao")
  @NotNull
  private LocalDateTime dataEdicao;

  @Column(name = "data_reativacao")
  private LocalDateTime dataReativacao;

  @PrePersist
  protected void onCreate() {
    dataCriacao = LocalDateTime.now();
    dataEdicao = LocalDateTime.now();
  }

  @PreUpdate
  protected void onUpdate() {
    dataEdicao = LocalDateTime.now();
  }

  public Fornecedor(FornecedorRequest request) {
    this.pessoa = Pessoa.criarDe(request);
    this.documento = request.getDocumento();
    this.inscricaoEstadual = request.getInscricaoEstadual();
    this.razaoSocial = request.getRazaoSocial();
    this.nomeFantasia = request.getNomeFantasia();
  }

  public void inativar() {
    this.pessoa.setStatus(StatusPessoa.INATIVO);
  }

  public void reativar() {
    if (this.pessoa.getStatus() != StatusPessoa.INATIVO) {
      throw new APIException(HttpStatus.CONFLICT, ErrorCode.FORNECEDOR_JA_ATIVO, this.id);
    }
    this.pessoa.setStatus(StatusPessoa.ATIVO);
    this.dataReativacao = LocalDateTime.now();
  }

  public void alterarDadosFornecedor(FornecedorAlteracaoRequest request) {
    ValidationHelper.validaStringEmBranco(request.getRazaoSocial())
        .ifPresent(valor -> this.razaoSocial = valor);
    ValidationHelper.validaStringEmBranco(request.getNomeFantasia())
        .ifPresent(valor -> this.nomeFantasia = valor);
    ValidationHelper.validaStringEmBranco(request.getInscricaoEstadual())
        .ifPresent(valor -> this.inscricaoEstadual = valor);
    this.pessoa.atualizar(request);
    this.dataEdicao = LocalDateTime.now();
  }
}
