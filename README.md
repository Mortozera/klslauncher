# KLSLauncher

Launcher automotivo independente, desenvolvido para centrais Android e com foco no Jeep Renegade e na plataforma K2401 NWD.

[Baixar APK](https://github.com/Mortozera/litedashtheme/releases/latest) · [Relatar problema](https://github.com/Mortozera/litedashtheme/issues) · [Página do projeto](https://mortozera.github.io/litedashtheme/)

## Recursos

- Painel personalizável, instrumentos e temas automotivos.
- Diagnóstico OBD2 com adaptadores compatíveis, incluindo ELM327.
- Monitor experimental de eventos CANBUS NWD, sem comandos de controle do veículo.
- Garagem, manutenção, abastecimentos e histórico de viagens.
- Integração com aplicativos de navegação e mídia da central.

A compatibilidade com Raise-JEEP, TPMS, climatização e câmera depende do equipamento e ainda está em validação. Não utilize o painel como instrumento de segurança.

## Instalação e desenvolvimento

Baixe o APK nas Releases ou o artefato de teste em Actions. JDK 17 e Android SDK 37 são necessários para compilar:

```sh
./gradlew assembleGithubRelease
```

## Licença e atribuições

Projeto independente, sem vínculo oficial com Jeep, Stellantis ou NWD. Código sob [GPL-3.0](LICENSE), derivado do projeto LiteDash de Irving Guerra ([origem](https://github.com/IrvingGuerra/litedash)). O nome e o logotipo originais não são abrangidos pela licença do código.

Receitas de TPMS derivadas de [OBDb](https://github.com/OBDb), CC BY-SA 4.0. Integração de rádio baseada em [OpenRadioFM](https://github.com/kapi21/OpenRadioFM) (Apache-2.0) e [Radio+](https://github.com/edman01/radio-plus-open) (MIT).
