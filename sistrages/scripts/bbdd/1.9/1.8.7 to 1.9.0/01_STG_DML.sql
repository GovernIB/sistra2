update SISTRAGES.STG_CNFGLO set CFG_VALOR = '1.9' where cfg_prop = 'sistra2.version';
update SISTRAGES.STG_CNFGLO set CFG_VALOR = '0' where cfg_prop = 'sistra2.version.patch';

INSERT INTO SISTRAGES.STG_CNFGLO (
    CFG_CODIGO, CFG_PROP, CFG_VALOR, CFG_DESCR, CFG_NOMOD
) VALUES (
    STG_CNFGLO_SEQ.NEXTVAL,
    'sistrahelp.registrosCSV',
    '100000',
    'Nombre màxim de registres per a la descàrrega a un fitxer CSV',
    0
);

INSERT INTO SISTRAGES.STG_CNFGLO (
    CFG_CODIGO, CFG_PROP, CFG_VALOR, CFG_DESCR, CFG_NOMOD
) VALUES (
    STG_CNFGLO_SEQ.NEXTVAL,
    'sistrahelp.filtroEvento.maxValores',
    '20',
    'Nombre màxim de valors suggerits en el filtre avançat d''esdeveniments',
    0
);

INSERT INTO SISTRAGES.STG_CNFGLO (
    CFG_CODIGO, CFG_PROP, CFG_VALOR, CFG_DESCR, CFG_NOMOD
) VALUES (
    STG_CNFGLO_SEQ.NEXTVAL,
    'sistrahelp.filtroEvento.maxRegistros',
    '100',
    'Nombre màxim de registres recents analitzats per obtenir suggeriments del filtre d''esdeveniments',
    0
);

commit;