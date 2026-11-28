/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.NexGen.nutriiftm.model;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


/**
 *
 * @author ricbo
 * @autor ALEJANDRO CALABRIA O MELHOR BACK-ENDER DO BRASIL
 * :)
 */

@Getter
@Setter
@Entity
@Table(name = "cooperativa")
@NoArgsConstructor
@AllArgsConstructor
public class Cooperativa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long cooCodigo;

    private String cooNome;
    private String cooCNPJ;
    private String cooEndereco;
    private String cooCidade;
    private String cooTelefone;

    @Column(length = 500)
    private String cooFotoUrl;

    @OneToMany(mappedBy = "cooperativa", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Fabricante> fabricantes = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cooDonoCodigo")
    private Usuario dono;

    @ManyToMany
    @JoinTable(
            name = "cooperativa_membro",
            joinColumns = @JoinColumn(name = "coo_codigo"),
            inverseJoinColumns = @JoinColumn(name = "usu_codigo")
    )
    private Set<Usuario> membros = new HashSet<>();
    /*
    public ArrayList<Cooperativa> montarCooperativa(){
        ArrayList<Cooperativa> res = new ArrayList<>();
        Cooperativa coo = new Cooperativa(1, "Cooper Safra", "00.000.0000/00", "Rua x", "Uberlândia");  
        res.add(coo);
        return res;
    }
    */
}
