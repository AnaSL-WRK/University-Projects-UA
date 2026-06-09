import React from "react";



import './InfoMovie.css';

import { Link } from 'react-router-dom';

import { default as logo } from '../../img/MovInfo.png';
import { BsSearch } from 'react-icons/bs';
import { AiOutlineHome } from 'react-icons/ai';
import { BiTestTube } from 'react-icons/bi';



export const NavBar = () => {

    return (
        <>
            <div className='navbar'>

                <div className="navBarLogoLinks">
                    <div className="logo">
                        <div><img src={logo} alt='logo' style={{width:"2em"}}/></div>
                        <p className="logoText"><b>MovInfo</b></p>
                    </div>
                    <div>
                        <Link to='/' className='link'>{<AiOutlineHome/>} Home</Link>
                        <Link to='/movie' className='link'>{<BiTestTube/>} <b>Exemplo de filme</b></Link>
                    </div>
                </div>
                <div className="search">
                    <form style={{display:"flex"}}>
                        <input className="searchBar" type="text" placeholder="Search" />
                        <button className="searchButton clickReact"><BsSearch/></button>
                    </form>
                </div>

            </div>
        </>
    );

}