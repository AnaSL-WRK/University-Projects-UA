import React from "react";

import "slick-carousel/slick/slick.css";
import "slick-carousel/slick/slick-theme.css";

import './Home.css';

import { NavBar } from './NavBar';
import { Content } from './Content';


export const Home = () => {
    return (
        <>
            <div className='Home'>
                <div>
                    <NavBar />
                </div>
                <div className='homeContent'>
                    <Content />
                </div>
            </div>
        </>
    );
}