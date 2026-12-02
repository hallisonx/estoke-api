package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.ProdutoRequest;
import br.com.estoke.estoke_api.entity.FabricanteEntity;
import br.com.estoke.estoke_api.entity.ProdutoEntity;
import br.com.estoke.estoke_api.repository.FabricanteRepository;
import br.com.estoke.estoke_api.repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.regex.Pattern;

@Service
public class ProdutoService {

    private static final Pattern CARACTERES_NAO_ALFANUMERICOS = Pattern.compile("[^a-z0-9]+");
    private static final DateTimeFormatter DATA_QR_CODE = DateTimeFormatter.BASIC_ISO_DATE;
    private final ProdutoRepository produtoRepository;
    private final FabricanteRepository fabricanteRepository;

    public ProdutoService(ProdutoRepository produtoRepository, FabricanteRepository fabricanteRepository) {
        this.produtoRepository = produtoRepository;
        this.fabricanteRepository = fabricanteRepository;
    }

    @Transactional
    public ProdutoEntity cadastrar(ProdutoRequest request) {
        ProdutoEntity produto = new ProdutoEntity();
        atualizarDados(produto, request);
        produto.setAtivo(true);
        produtoRepository.saveAndFlush(produto);
        produto.setCodigoBarras(gerarCodigoBarras(produto.getId()));
        produto.setQrCode(gerarQrCode(produto));
        return produtoRepository.save(produto);
    }

    public List<ProdutoEntity> listar() {
        return produtoRepository.findAll();
    }

    public ProdutoEntity buscarPorId(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Produto não encontrado."));
    }

    @Transactional
    public ProdutoEntity atualizar(Long id, ProdutoRequest request) {
        ProdutoEntity produto = buscarPorId(id);
        atualizarDados(produto, request);
        return produtoRepository.save(produto);
    }

    @Transactional
    public void inativar(Long id) {
        ProdutoEntity produto = buscarPorId(id);
        produto.setAtivo(false);
        produtoRepository.save(produto);
    }

    private void atualizarDados(ProdutoEntity produto, ProdutoRequest request) {
        produto.setNome(request.nome());
        produto.setCor(request.cor());
        produto.setTamanho(request.tamanho());
        produto.setGenero(request.genero());
        produto.setTipoTecido(request.tipoTecido());
        produto.setFabricante(buscarFabricante(request.fabricanteId()));
        produto.setPeso(request.peso());
        produto.setGramatura(request.gramatura());
        produto.setDetalhes(request.detalhes());
        produto.setValorCompra(request.valorCompra());
        produto.setValorVenda(request.valorVenda());
        produto.setValorPromocional(request.valorPromocional());
        produto.setQuantidadeEstoque(request.quantidadeEstoque());
        produto.setAtivo(request.ativo());
    }

    private FabricanteEntity buscarFabricante(Long fabricanteId) {
        if (fabricanteId == null) {
            return null;
        }
        return fabricanteRepository.findById(fabricanteId)
                .orElseThrow(() -> new NoSuchElementException("Fabricante não encontrado."));
    }

    private String gerarCodigoBarras(Long id) {
        if (id == null || id > 9_999_999_999L) {
            throw new IllegalStateException("Não foi possível gerar um código de barras para o produto.");
        }

        String base = "20" + String.format(Locale.ROOT, "%010d", id);
        int soma = 0;
        for (int i = 0; i < base.length(); i++) {
            int digito = Character.digit(base.charAt(i), 10);
            soma += digito * (i % 2 == 0 ? 1 : 3);
        }
        int digitoVerificador = (10 - soma % 10) % 10;
        return base + digitoVerificador;
    }

    private String gerarQrCode(ProdutoEntity produto) {
        List<String> segmentos = new ArrayList<>();
        adicionarSegmento(segmentos, produto.getNome());
        adicionarSegmento(segmentos, produto.getCor());
        adicionarSegmento(segmentos, produto.getTamanho());
        adicionarSegmento(segmentos, decimalParaSegmento(produto.getGramatura()));
        adicionarSegmento(segmentos, produto.getTipoTecido() == null
                ? null : produto.getTipoTecido().getValor());
        adicionarSegmento(segmentos, decimalParaSegmento(produto.getPeso()));
        adicionarSegmento(segmentos, decimalParaSegmento(produto.getValorVenda()));
        segmentos.add(LocalDate.now().format(DATA_QR_CODE));
        segmentos.add(produto.getId().toString());
        return String.join("-", segmentos);
    }

    private void adicionarSegmento(List<String> segmentos, String valor) {
        if (valor != null && !valor.isBlank()) {
            segmentos.add(normalizarSegmento(valor));
        }
    }

    private String decimalParaSegmento(BigDecimal valor) {
        return valor == null ? null : valor.stripTrailingZeros().toPlainString().replace(".", "p");
    }

    private String normalizarSegmento(String valor) {
        String semAcentos = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        String segmento = CARACTERES_NAO_ALFANUMERICOS.matcher(semAcentos)
                .replaceAll("-");
        segmento = segmento.replaceAll("^-|-$", "");
        return segmento.length() > 80 ? segmento.substring(0, 80) : segmento;
    }
}
