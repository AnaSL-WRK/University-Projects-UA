import React from "react";




export const Content = () => {

    return(<>
        <div className='content'>
            <div className='contentTitle'>
                <div>
                    <h1>The Details</h1>
                </div>
                <div>
                    <p>2011 - 16 - 1 h 41 min</p>
                </div>
            </div>
            <div className='contentInfo'>
                <div>
                    <img src="https://m.media-amazon.com/images/M/MV5BMTYwOTk0OTI0MF5BMl5BanBnXkFtZTgwOTA1NTM2MTI@._V1_FMjpg_UX790_.jpg"
                    alt="Movie Poster" style={{width:"20em"}}/>
                </div>
                <div className="movieDetails">
                    <p style={{marginTop:"1em"}}>When a family of raccoons discover worms
                    living underneath the sod in Jeff and Nealy's
                    backyard, this pest problem begins a darkly
                    comic and wild chain reaction of domestic tension,
                    infidelity and murder.</p>
                    <p style={{marginTop:"1em"}}>Direção: Jacob Estes</p>
                    <p style={{marginTop:"1em"}}>Roteiro: Jacob Estes</p>
                    <p style={{marginTop:"1em"}}>Artistas: Tobey Maguire - Elizabeth Banks - Laura Linney</p>
                </div>
            </div>
        </div>
    </>);



}