package com.pranta.ticketing;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController 
public class helloController {
    
    @RequestMapping ("/")
    public String show(){
        return "Hello World";
    }
}
