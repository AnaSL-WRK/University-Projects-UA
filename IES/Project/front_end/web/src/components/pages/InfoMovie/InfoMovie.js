import React from "react";



import './InfoMovie.css';

import { NavBar } from './NavBar';
import { Content } from './Content';


export const InfoMovie = () => {
    return (
        <>
            <div className='Home'>
                <div>
                    <NavBar />
                </div>
                <div className='infoContent'>
                    <Content />
                </div>
            </div>
        </>
    );
}