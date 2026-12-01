package com.ParkeoX.ParkeoX.services.brand;

import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportRequestDTO;
import com.ParkeoX.ParkeoX.DTO.request.brandDTO.BrandImportResultDTO;
import com.ParkeoX.ParkeoX.exceptions.NotFoundException;
import com.ParkeoX.ParkeoX.models.Brand;
import com.ParkeoX.ParkeoX.repository.brandRepository.BrandRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BrandService implements IBrandService {

    /** Maximo de filas por cargue masivo. */
    public static final int MAX_FILAS_IMPORTACION = 2000;

    private final BrandRepository repo;

    @Override
    public List<BrandDTO> findAll() {
        return repo.findAll(Sort.by("name")).stream().map(this::toDTO).toList();
    }

    @Override
    public BrandDTO create(BrandDTO dto) {
        String nombre = limpiar(dto.getName());
        validarFormato(nombre).ifPresent(m -> { throw new RuntimeException(m); });
        validarNoExiste(nombre, null);
        return toDTO(repo.save(Brand.builder().name(nombre).build()));
    }

    @Override
    public BrandDTO update(Long id, BrandDTO dto) {
        Brand brand = repo.findById(id).orElseThrow(() -> new NotFoundException("Marca no encontrada"));
        String nombre = limpiar(dto.getName());
        validarFormato(nombre).ifPresent(m -> { throw new RuntimeException(m); });
        validarNoExiste(nombre, id);
        brand.setName(nombre);
        return toDTO(repo.save(brand));
    }

    @Override
    public void delete(Long id) {
        Brand brand = repo.findById(id).orElseThrow(() -> new NotFoundException("Marca no encontrada"));
        repo.delete(brand);
    }

    /**
     * Cargue masivo. Cada fila se clasifica en:
     *   VALIDA (simulacion) / CREADA → se crea
     *   INVALIDA         → vacia, muy corta/larga o con caracteres no permitidos
     *   REPETIDA_ARCHIVO → el mismo nombre aparece antes en el archivo
     *   YA_EXISTE        → ya hay una marca con ese nombre
     * Los repetidos se detectan sin distinguir mayusculas, tildes ni espacios extra ("Citroën" = "CITROEN").
     * Las filas con problemas se omiten; las validas se guardan juntas en una sola transaccion.
     */
    @Override
    @Transactional
    public BrandImportResultDTO importar(BrandImportRequestDTO request, boolean simular) {
        List<BrandImportRequestDTO.Fila> filas = request == null || request.getFilas() == null ? List.of() : request.getFilas();
        if (filas.isEmpty()) throw new RuntimeException("El archivo no tiene marcas para cargar");
        if (filas.size() > MAX_FILAS_IMPORTACION) {
            throw new RuntimeException("El archivo supera el maximo de " + MAX_FILAS_IMPORTACION + " filas por cargue");
        }

        Map<String, String> existentes = new HashMap<>();
        repo.findAll().forEach(b -> existentes.put(clave(b.getName()), b.getName()));
        /** clave normalizada -> primera fila del archivo donde aparecio */
        Map<String, Integer> vistas = new HashMap<>();

        List<BrandImportResultDTO.Fila> resultado = new ArrayList<>();
        List<Brand> nuevas = new ArrayList<>();

        for (int i = 0; i < filas.size(); i++) {
            BrandImportRequestDTO.Fila f = filas.get(i);
            int numero = f.getFila() != null ? f.getFila() : i + 2;
            String nombre = limpiar(f.getNombre());
            String clave = clave(nombre);

            String estado;
            String motivo = null;
            Optional<String> error = validarFormato(nombre);
            if (error.isPresent()) {
                estado = "INVALIDA";
                motivo = error.get();
            } else if (vistas.containsKey(clave)) {
                estado = "REPETIDA_ARCHIVO";
                motivo = "Repetida en el archivo (fila " + vistas.get(clave) + ")";
            } else {
                vistas.put(clave, numero);
                if (existentes.containsKey(clave)) {
                    estado = "YA_EXISTE";
                    motivo = "Ya existe como \"" + existentes.get(clave) + "\"";
                } else {
                    estado = simular ? "VALIDA" : "CREADA";
                    nuevas.add(Brand.builder().name(nombre).build());
                }
            }

            resultado.add(BrandImportResultDTO.Fila.builder()
                    .fila(numero).nombre(nombre).estado(estado).motivo(motivo).build());
        }

        if (!simular && !nuevas.isEmpty()) repo.saveAll(nuevas);

        return BrandImportResultDTO.builder()
                .simulacion(simular)
                .total(filas.size())
                .creadas(nuevas.size())
                .filas(resultado)
                .build();
    }

    // ---------- validaciones ----------

    /** Quita espacios al inicio/fin y deja un solo espacio entre palabras. */
    private String limpiar(String nombre) {
        return nombre == null ? "" : nombre.trim().replaceAll("\\s+", " ");
    }

    /** Clave para comparar: sin tildes ni mayusculas ("Citroën " → "citroen"). */
    private String clave(String nombre) {
        String sinTildes = Normalizer.normalize(limpiar(nombre), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    private Optional<String> validarFormato(String nombre) {
        if (nombre.isEmpty()) return Optional.of("El nombre esta vacio");
        if (nombre.length() < 2 || nombre.length() > 60) return Optional.of("Debe tener entre 2 y 60 caracteres");
        if (!nombre.matches("^[\\p{L}\\p{N}][\\p{L}\\p{N} .&'\\-/]*$")) {
            return Optional.of("Solo se permiten letras, numeros, espacios y . & ' - /");
        }
        return Optional.empty();
    }

    /** Evita repetidos sin distinguir mayusculas ni tildes (el indice unico de la BD si los distingue). */
    private void validarNoExiste(String nombre, Long idActual) {
        String clave = clave(nombre);
        repo.findAll().stream()
                .filter(b -> !Objects.equals(b.getId(), idActual) && clave(b.getName()).equals(clave))
                .findFirst()
                .ifPresent(b -> { throw new RuntimeException("Ya existe la marca \"" + b.getName() + "\""); });
    }

    private BrandDTO toDTO(Brand b) {
        return BrandDTO.builder().id(b.getId()).name(b.getName()).build();
    }
}
