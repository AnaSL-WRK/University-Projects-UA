import React from "react";

import Resposive from "./Responsive";
import "slick-carousel/slick/slick.css";
import "slick-carousel/slick/slick-theme.css";


export const Content = () => {

    return(<>
        <div className='content'>
            <Resposive title="Novas avaliações"/>
            <Resposive title="Novos filmes de ação"/>
        </div>
    </>);



}