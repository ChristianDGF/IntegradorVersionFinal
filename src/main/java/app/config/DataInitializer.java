package app.config;

import app.entidades.*;
import app.repo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Configuration
public class DataInitializer {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Bean
    @Transactional
    CommandLineRunner initDatabase(
            CentroMedicoRepo centroMedicoRepo,
            TipoEquipoMedicoRepo tipoEquipoMedicoRepo,
            UsuarioRepo usuarioRepo,
            ClienteRepo clienteRepo,
            EquipoMedicoRepo equipoMedicoRepo,
            FotoRepo fotoRepo) {

        return args -> {
            // Check if data already exists
            if (centroMedicoRepo.count() > 0) {
                System.out.println("Database already initialized. Skipping initialization.");
                return;
            }

            System.out.println("Initializing database with sample data...");

            // Initialize Medical Centers
            List<CentroMedico> centros = initializeCentrosMedicos(centroMedicoRepo);

            // Initialize Equipment Types
            List<TipoEquipoMedico> tipos = initializeTiposEquipoMedico(tipoEquipoMedicoRepo);

            // Initialize Users and Clients
            List<Cliente> clientes = initializeUsuariosYClientes(usuarioRepo, clienteRepo, centros);

            // Initialize Medical Equipment
            initializeEquiposMedicos(equipoMedicoRepo, fotoRepo, centros, tipos);

            System.out.println("Database initialization completed successfully!");
            System.out.println("Created: " + centros.size() + " medical centers");
            System.out.println("Created: " + tipos.size() + " equipment types");
            System.out.println("Created: " + clientes.size() + " clients");
            System.out.println("Created: " + equipoMedicoRepo.count() + " medical equipment items");
        };
    }

    private List<CentroMedico> initializeCentrosMedicos(CentroMedicoRepo repo) {
        List<CentroMedico> centros = new ArrayList<>();

        centros.add(new CentroMedico(
            "123456789",
            "Hospital General Santo Domingo",
            "Av. Independencia #123, Santo Domingo",
            "809-555-0001",
            true,
            "18.4861,-69.9312"
        ));

        centros.add(new CentroMedico(
            "987654321",
            "Centro Médico del Este",
            "Calle Principal #456, Santo Domingo Este",
            "809-555-0002",
            true,
            "18.4927,-69.8597"
        ));

        centros.add(new CentroMedico(
            "456789123",
            "Clínica Santiago Medical",
            "Av. 27 de Febrero #789, Santiago",
            "809-555-0003",
            true,
            "19.4517,-70.6970"
        ));

        centros.add(new CentroMedico(
            "789123456",
            "Hospital Pediátrico Dr. Hugo Mendoza",
            "Av. Konrad Adenauer, Santo Domingo Norte",
            "809-555-0004",
            true,
            "18.5204,-69.9370"
        ));

        centros.add(new CentroMedico(
            "321654987",
            "Centro de Diagnóstico Avanzado",
            "Av. Abraham Lincoln #234, Santo Domingo",
            "809-555-0005",
            true,
            "18.4747,-69.9107"
        ));

        return repo.saveAll(centros);
    }

    private List<TipoEquipoMedico> initializeTiposEquipoMedico(TipoEquipoMedicoRepo repo) {
        List<TipoEquipoMedico> tipos = new ArrayList<>();

        // Imaging Equipment
        tipos.add(createTipo("Resonancia Magnética"));
        tipos.add(createTipo("Tomógrafo"));
        tipos.add(createTipo("Rayos X"));
        tipos.add(createTipo("Ecógrafo"));
        tipos.add(createTipo("Mamógrafo"));

        // Monitoring Equipment
        tipos.add(createTipo("Monitor de Signos Vitales"));
        tipos.add(createTipo("Electrocardiograma"));
        tipos.add(createTipo("Monitor Fetal"));
        tipos.add(createTipo("Oxímetro de Pulso"));

        // Life Support Equipment
        tipos.add(createTipo("Ventilador Mecánico"));
        tipos.add(createTipo("Desfibrilador"));
        tipos.add(createTipo("Bomba de Infusión"));
        tipos.add(createTipo("Máquina de Diálisis"));

        // Surgical Equipment
        tipos.add(createTipo("Mesa Quirúrgica"));
        tipos.add(createTipo("Lámpara Quirúrgica"));
        tipos.add(createTipo("Electrobisturí"));
        tipos.add(createTipo("Torre de Laparoscopia"));

        // Laboratory Equipment
        tipos.add(createTipo("Analizador de Sangre"));
        tipos.add(createTipo("Microscopio"));
        tipos.add(createTipo("Centrífuga"));
        tipos.add(createTipo("Autoclave"));

        // Other Equipment
        tipos.add(createTipo("Cama Hospitalaria"));
        tipos.add(createTipo("Silla de Ruedas"));
        tipos.add(createTipo("Camilla de Transporte"));
        tipos.add(createTipo("Incubadora Neonatal"));

        return repo.saveAll(tipos);
    }

    private TipoEquipoMedico createTipo(String nombre) {
        TipoEquipoMedico tipo = new TipoEquipoMedico();
        tipo.setNombre(nombre);
        return tipo;
    }

    private List<Cliente> initializeUsuariosYClientes(UsuarioRepo usuarioRepo, ClienteRepo clienteRepo, List<CentroMedico> centros) {
        List<Cliente> clientes = new ArrayList<>();

        // Admin user
        Usuario him = new Usuario(
            "him",
            "him@xelectmedical.com",
            passwordEncoder.encode("him"),
            "He is Him",
            "00100210301",
            "859-555-9999",
            "Oficina Central",
            "Admin"
        );
        him.setActivo(true);
        usuarioRepo.save(him);

        Usuario admin = new Usuario(
            "admin",
            "admin@xelectmedical.com",
            passwordEncoder.encode("admin"),
            "Admin",
            "00100200302",
            "849-555-9999",
            "Oficina Central",
            "Personal Administrativo"
        );
        admin.setActivo(true);
        usuarioRepo.save(admin);

        Usuario lol = new Usuario(
            "lol",
            "lol@lol.com",
            passwordEncoder.encode("1234"),
            "LOL Admin",
            "00100200303",
            "809-555-1234",
            "Oficina Central",
            "Admin"
        );
        lol.setActivo(true);
        usuarioRepo.save(lol);

        // Technical support users
        Usuario Tecnico1 = new Usuario(
            "jperez",
            "jperez@xelectmedical.com",
            passwordEncoder.encode("tech123"),
            "Juan Pérez",
            "00100200323",
            "809-555-1201",
            "Santo Domingo",
            "Tecnico"
        );
        Tecnico1.setActivo(true);
        usuarioRepo.save(Tecnico1);

        Usuario Tecnico2 = new Usuario(
            "mrodriguez",
            "mrodriguez@xelectmedical.com",
            passwordEncoder.encode("tech123"),
            "María Rodríguez",
            "00170200302",
            "829-555-1002",
            "Santiago",
            "Tecnico"
        );
        Tecnico2.setActivo(true);
        usuarioRepo.save(Tecnico2);

        // Create clients for each medical center
        int clientIndex = 0;
        for (CentroMedico centro : centros) {
            // Director/Administrator
            Cliente director = new Cliente(
                "director" + clientIndex,
                "director" + clientIndex + "@" + centro.getNombre().toLowerCase().replace(" ", "") + ".com",
                passwordEncoder.encode("password123"),
                "Dr. Director " + centro.getNombre(),
                "001" + String.format("%08d", clientIndex++),
                "809-145-2" + String.format("%03d", clientIndex),
                centro.getDireccion(),
                centro,
                "Cliente"
            );
            director.setActivo(true);
            director.setVerificado(true);
            clientes.add(clienteRepo.save(director));

            // Biomedical Engineer
            Cliente ingeniero = new Cliente(
                "ingeniero" + clientIndex,
                "ingeniero" + clientIndex + "@" + centro.getNombre().toLowerCase().replace(" ", "") + ".com",
                passwordEncoder.encode("password123"),
                "Ing. Biomédico " + centro.getNombre(),
                "002" + String.format("%08d", clientIndex++),
                "809-555-3" + String.format("%03d", clientIndex),
                centro.getDireccion(),
                centro,
                "Cliente"
            );
            ingeniero.setActivo(true);
            ingeniero.setVerificado(true);
            clientes.add(clienteRepo.save(ingeniero));

            // Equipment Operator
            Cliente operador = new Cliente(
                "operador" + clientIndex,
                "operador" + clientIndex + "@" + centro.getNombre().toLowerCase().replace(" ", "") + ".com",
                passwordEncoder.encode("password123"),
                "Operador " + centro.getNombre(),
                "003" + String.format("%08d", clientIndex++),
                "809-555-4" + String.format("%03d", clientIndex),
                centro.getDireccion(),
                centro,
                "Cliente"
            );
            operador.setActivo(true);
            operador.setVerificado(false); // Some unverified for testing
            clientes.add(clienteRepo.save(operador));
        }
        for(int i = 0; i < 5; i++) {
            for (CentroMedico centro : centros) {
                // Director/Administrator
                Cliente director = new Cliente(
                        "director" + clientIndex,
                        "director" + clientIndex + "@" + centro.getNombre().toLowerCase().replace(" ", "") + ".com",
                        passwordEncoder.encode("password123"),
                        "Dr. Director " + centro.getNombre(),
                        "09"+String.format("%01d", i) + String.format("%08d", clientIndex++),
                        "809-5"+ String.format("%01d", i)+"55-4" + String.format("%03d", clientIndex),
                        centro.getDireccion(),
                        centro,
                        "Cliente"
                );
                director.setActivo(true);
                director.setVerificado(true);
                clientes.add(clienteRepo.save(director));

                // Biomedical Engineer
                Cliente ingeniero = new Cliente(
                        "ingeniero" + clientIndex,
                        "ingeniero" + clientIndex + "@" + centro.getNombre().toLowerCase().replace(" ", "") + ".com",
                        passwordEncoder.encode("password123"),
                        "Ing. Biomédico " + centro.getNombre(),
                        "09"+String.format("%01d", i) + String.format("%08d", clientIndex++),
                        "809-5"+ String.format("%01d", i)+"55-4" + String.format("%03d", clientIndex),
                        centro.getDireccion(),
                        centro,
                        "Cliente"
                );
                ingeniero.setActivo(true);
                ingeniero.setVerificado(true);
                clientes.add(clienteRepo.save(ingeniero));

                // Equipment Operator
                Cliente operador = new Cliente(
                        "operador" + clientIndex,
                        "operador" + clientIndex + "@" + centro.getNombre().toLowerCase().replace(" ", "") + ".com",
                        passwordEncoder.encode("password123"),
                        "Operador " + centro.getNombre(),
                        "09"+String.format("%01d", i) + String.format("%08d", clientIndex++),
                        "809-5"+ String.format("%01d", i)+"55-4" + String.format("%03d", clientIndex),
                        centro.getDireccion(),
                        centro,
                        "Cliente"
                );
                operador.setActivo(true);
                operador.setVerificado(false); // Some unverified for testing
                clientes.add(clienteRepo.save(operador));
            }

        }

        Cliente cliente = new Cliente(
                "cliente",
                "cliente@cliente.com",
                passwordEncoder.encode("cliente"),
                "Cliente",
                "111" + String.format("%08d", clientIndex++),
                "809-575-4" + String.format("%03d", clientIndex),
                "su casa",
                centros.getFirst(),
                "Cliente"
        );
        cliente.setActivo(true);
        cliente.setVerificado(false); // Some unverified for testing
        clientes.add(clienteRepo.save(cliente));


        Usuario tecnico = new Usuario(
                "tecnico",
                "tecnico@xelectmedical.com",
                passwordEncoder.encode("tecnico"),
                "Tecnico",
                "10128200302",
                "809-585-1002",
                "Santiago",
                "Tecnico"
        );
        tecnico.setActivo(true);
        usuarioRepo.save(tecnico);


        return clientes;
    }

    private void initializeEquiposMedicos(EquipoMedicoRepo equipoRepo, FotoRepo fotoRepo,
                                         List<CentroMedico> centros, List<TipoEquipoMedico> tipos) {
        Random random = new Random();
        String[] marcas = {"Siemens", "GE Healthcare", "Philips", "Toshiba", "Mindray", "Dräger", "Medtronic"};

        for (CentroMedico centro : centros) {
            // Add 10-15 equipment items per medical center
            int numEquipos = 10 + random.nextInt(6);

            for (int i = 0; i < numEquipos; i++) {
                TipoEquipoMedico tipo = tipos.get(random.nextInt(tipos.size()));
                String marca = marcas[random.nextInt(marcas.length)];

                EquipoMedico equipo = new EquipoMedico();
                String serviceCode = generarServiceCode(centro, tipo.getNombre(), i + 1);
                equipo.setServiceCode(serviceCode);
                equipo.setModelo(marca + " " + tipo.getNombre() + " Model " + (2020 + random.nextInt(5)));
                equipo.setTipo(tipo);
                equipo.setNoSerie(generateSerialNumber(random));
                equipo.setAnoDeFabricacion(Year.of(2010 + random.nextInt(8)));
                equipo.setContrasenaDisp(random.nextBoolean() ? "admin123" : "");
                equipo.setInformacionAdiciona(generateAdditionalInfo(tipo, marca));
                equipo.setCentroMedico(centro);
                equipoRepo.save(equipo);
            }
        }
    }

    private String generateSerialNumber(Random random) {
        return String.format("%c%c%d%c%c%d%d%d",
            (char) ('A' + random.nextInt(26)),
            (char) ('A' + random.nextInt(26)),
            random.nextInt(10),
            (char) ('A' + random.nextInt(26)),
            (char) ('A' + random.nextInt(26)),
            random.nextInt(10),
            random.nextInt(10),
            random.nextInt(10)
        );
    }

    private String generateAdditionalInfo(TipoEquipoMedico tipo, String marca) {
        StringBuilder info = new StringBuilder();
        info.append("Fabricante: ").append(marca).append("\n");
        info.append("Tipo: ").append(tipo.getNombre()).append("\n");
        info.append("Estado: Operativo\n");
        info.append("Último mantenimiento: Pendiente de registro\n");
        info.append("Garantía: Vigente\n");
        info.append("Ubicación: Área de ").append(getAreaByTipo(tipo.getNombre()));
        return info.toString();
    }

    private String getAreaByTipo(String tipoNombre) {
        if (tipoNombre.contains("Resonancia") || tipoNombre.contains("Tomógrafo") || tipoNombre.contains("Rayos")) {
            return "Imagenología";
        } else if (tipoNombre.contains("Monitor") || tipoNombre.contains("Ventilador")) {
            return "UCI";
        } else if (tipoNombre.contains("Quirúrgica") || tipoNombre.contains("Electrobisturí")) {
            return "Quirófano";
        } else if (tipoNombre.contains("Analizador") || tipoNombre.contains("Microscopio")) {
            return "Laboratorio";
        } else {
            return "General";
        }
    }

    public String generarServiceCode(CentroMedico centro, String tipo, long count) {
        String prefCentro = centro.getNombre().substring(0, 3).toUpperCase();
        String prefTipo = tipo.substring(0, 3).toUpperCase();

        String numeracion = String.format("%04d", count);

        return prefCentro + "-" + prefTipo + "-" + numeracion;
    }

}